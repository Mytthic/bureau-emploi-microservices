package tn.bureauemploi.reputationservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.dto.ActionRequest;
import tn.bureauemploi.reputationservice.dto.ActionResponse;
import tn.bureauemploi.reputationservice.dto.ComplaintResponse;
import tn.bureauemploi.reputationservice.dto.EscalateRequest;
import tn.bureauemploi.reputationservice.dto.ResolveRequest;
import tn.bureauemploi.reputationservice.entity.Complaint;
import tn.bureauemploi.reputationservice.entity.MediationAction;
import tn.bureauemploi.reputationservice.entity.MediationAgent;
import tn.bureauemploi.reputationservice.enums.ComplaintStatus;
import tn.bureauemploi.reputationservice.exception.ConflictException;
import tn.bureauemploi.reputationservice.exception.ForbiddenException;
import tn.bureauemploi.reputationservice.exception.NotFoundException;
import tn.bureauemploi.reputationservice.mapper.AgentMapper;
import tn.bureauemploi.reputationservice.mapper.ComplaintMapper;
import tn.bureauemploi.reputationservice.messaging.event.ReputationEvent;
import tn.bureauemploi.reputationservice.repository.ComplaintRepository;
import tn.bureauemploi.reputationservice.repository.MediationActionRepository;
import tn.bureauemploi.reputationservice.repository.MediationAgentRepository;

/**
 * OFFICIAL complaints and the mediation.
 *
 *   OPEN -> (first action) IN_MEDIATION -> RESOLVED or ESCALATED (closedAt is set)
 *
 * Confidential: only the agent in charge (and the ADMIN, for audit) can read a complaint.
 * Every intervention is logged as a MediationAction (never modified or deleted).
 */
@Service
@Transactional
public class ComplaintService {

	private final ComplaintRepository complaints;
	private final MediationActionRepository actions;
	private final AgentService agentService;
	private final MediationAgentRepository agents;
	private final ApplicationEventPublisher events;

	public ComplaintService(ComplaintRepository complaints, MediationActionRepository actions,
			AgentService agentService, MediationAgentRepository agents, ApplicationEventPublisher events) {
		this.complaints = complaints;
		this.actions = actions;
		this.agentService = agentService;
		this.agents = agents;
		this.events = events;
	}

	// ---------------------------------------------------------------- read

	/** An agent sees HER complaints; the admin sees all of them. */
	@Transactional(readOnly = true)
	public List<ComplaintResponse> findAll(UUID callerKeycloakId, boolean admin, ComplaintStatus status) {
		List<Complaint> list;
		if (admin) {
			list = (status == null) ? complaints.findAllByOrderByOpenedAtDesc()
					: complaints.findByStatusOrderByOpenedAtDesc(status);
		} else {
			UUID agentId = agentService.requireActiveAgent(callerKeycloakId).getId();
			list = (status == null) ? complaints.findByAgent_IdOrderByOpenedAtDesc(agentId)
					: complaints.findByAgent_IdAndStatusOrderByOpenedAtDesc(agentId, status);
		}
		return list.stream().map(ComplaintMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public ComplaintResponse findById(UUID callerKeycloakId, boolean admin, UUID id) {
		Complaint c = get(id);
		if (!admin) {
			requireInCharge(c, agentService.requireActiveAgent(callerKeycloakId));
		}
		return ComplaintMapper.toResponse(c);
	}

	@Transactional(readOnly = true)
	public List<ActionResponse> actions(UUID callerKeycloakId, boolean admin, UUID id) {
		Complaint c = get(id);
		if (!admin) {
			requireInCharge(c, agentService.requireActiveAgent(callerKeycloakId));
		}
		Map<UUID, String> names = agents.findAll().stream()
				.collect(Collectors.toMap(MediationAgent::getKeycloakUserId, AgentMapper::nameOf));
		return actions.findByComplaint_IdOrderByActionDateAsc(c.getId()).stream()
				.map(a -> ComplaintMapper.toResponse(a, names.get(a.getAgentKeycloakId()))).toList();
	}

	// ---------------------------------------------------------------- mediation

	/** Nadia logs an intervention. The first one moves the complaint to IN_MEDIATION. */
	public ActionResponse addAction(UUID agentKeycloakId, UUID id, ActionRequest body) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		Complaint c = get(id);
		requireInCharge(c, agent);
		if (c.getStatus().isClosed()) {
			throw new ConflictException("This complaint is " + c.getStatus() + ": no more actions can be added");
		}
		if (c.getStatus() == ComplaintStatus.OPEN) {
			c.setStatus(ComplaintStatus.IN_MEDIATION);
		}
		MediationAction a = new MediationAction();
		a.setComplaint(c);
		a.setActionType(body.actionType());
		a.setDescription(body.description());
		a.setOutcome(body.outcome());
		a.setAgentKeycloakId(agentKeycloakId);   // who did it (audit log)
		return ComplaintMapper.toResponse(actions.save(a), AgentMapper.nameOf(agent));
	}

	/** Nadia documents how the problem was solved. */
	public ComplaintResponse resolve(UUID agentKeycloakId, UUID id, ResolveRequest body) {
		Complaint c = inChargeComplaint(agentKeycloakId, id);
		moveTo(c, ComplaintStatus.RESOLVED);
		c.setResolution(body.resolution());
		c.setClosedAt(LocalDateTime.now());
		tellCandidate("complaint.resolved", c);
		return ComplaintMapper.toResponse(c);
	}

	/** Nadia sends the case to a competent authority (e.g. labour inspectorate). */
	public ComplaintResponse escalate(UUID agentKeycloakId, UUID id, EscalateRequest body) {
		Complaint c = inChargeComplaint(agentKeycloakId, id);
		moveTo(c, ComplaintStatus.ESCALATED);
		c.setEscalatedTo(body.escalatedTo());
		c.setResolution(body.reason());   // why it was escalated
		c.setClosedAt(LocalDateTime.now());
		tellCandidate("complaint.escalated", c);
		return ComplaintMapper.toResponse(c);
	}

	// ---------------------------------------------------------------- helpers

	private void tellCandidate(String routingKey, Complaint c) {
		events.publishEvent(ReputationEvent.forCandidate(routingKey, c.getId(),
				c.getComplaintRequest().getRequesterKeycloakId()));
	}

	private Complaint get(UUID id) {
		return complaints.findById(id).orElseThrow(() -> new NotFoundException("Complaint " + id + " not found"));
	}

	private Complaint inChargeComplaint(UUID agentKeycloakId, UUID id) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		Complaint c = get(id);
		requireInCharge(c, agent);
		return c;
	}

	private void requireInCharge(Complaint c, MediationAgent agent) {
		if (!c.getAgent().getId().equals(agent.getId())) {
			throw new ForbiddenException("This complaint is handled by another agent (confidential)");
		}
	}

	private void moveTo(Complaint c, ComplaintStatus next) {
		if (!c.getStatus().canMoveTo(next)) {
			String hint = c.getStatus() == ComplaintStatus.OPEN ? " (log at least one mediation action first)" : "";
			throw new ConflictException("An " + c.getStatus() + " complaint cannot become " + next + hint);
		}
		c.setStatus(next);
	}
}
