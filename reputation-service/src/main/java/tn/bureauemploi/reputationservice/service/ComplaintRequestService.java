package tn.bureauemploi.reputationservice.service;

import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.client.CompanyDirectory;
import tn.bureauemploi.reputationservice.client.IdentityLookup;
import tn.bureauemploi.reputationservice.dto.ApproveRequest;
import tn.bureauemploi.reputationservice.dto.ComplaintRequestCreate;
import tn.bureauemploi.reputationservice.dto.ComplaintRequestResponse;
import tn.bureauemploi.reputationservice.dto.ComplaintResponse;
import tn.bureauemploi.reputationservice.dto.RejectRequest;
import tn.bureauemploi.reputationservice.entity.Complaint;
import tn.bureauemploi.reputationservice.entity.ComplaintRequest;
import tn.bureauemploi.reputationservice.entity.EmploymentFollowUp;
import tn.bureauemploi.reputationservice.entity.MediationAgent;
import tn.bureauemploi.reputationservice.enums.ComplaintRequestStatus;
import tn.bureauemploi.reputationservice.enums.FollowUpStatus;
import tn.bureauemploi.reputationservice.exception.ConflictException;
import tn.bureauemploi.reputationservice.exception.ForbiddenException;
import tn.bureauemploi.reputationservice.exception.NotFoundException;
import tn.bureauemploi.reputationservice.mapper.ComplaintMapper;
import tn.bureauemploi.reputationservice.messaging.event.ComplaintOpenedEvent;
import tn.bureauemploi.reputationservice.messaging.event.ComplaintRequestSubmittedEvent;
import tn.bureauemploi.reputationservice.messaging.event.ReputationEvent;
import tn.bureauemploi.reputationservice.repository.ComplaintRepository;
import tn.bureauemploi.reputationservice.repository.ComplaintRequestRepository;
import tn.bureauemploi.reputationservice.repository.EmploymentFollowUpRepository;

/**
 * Complaint REQUESTS: what a candidate sends to Nadia, BEFORE any official complaint.
 *
 *   Ahmed sends  -> SUBMITTED
 *   Nadia takes it (review) -> UNDER_REVIEW, she becomes the agent in charge
 *   Nadia approves -> APPROVED  + an official Complaint is created (OPEN)
 *   or Nadia rejects -> REJECTED with a reason (Ahmed can send a new, better request)
 *
 * Rule from the spec: ComplaintRequest != Complaint. Only the agent in charge opens the Complaint.
 */
@Service
@Transactional
public class ComplaintRequestService {

	private final ComplaintRequestRepository requests;
	private final ComplaintRepository complaints;
	private final EmploymentFollowUpRepository followUps;
	private final AgentService agentService;
	private final IdentityLookup identity;
	private final CompanyDirectory companies;
	private final ApplicationEventPublisher events;

	public ComplaintRequestService(ComplaintRequestRepository requests, ComplaintRepository complaints,
			EmploymentFollowUpRepository followUps, AgentService agentService, IdentityLookup identity,
			CompanyDirectory companies, ApplicationEventPublisher events) {
		this.requests = requests;
		this.complaints = complaints;
		this.followUps = followUps;
		this.agentService = agentService;
		this.identity = identity;
		this.companies = companies;
		this.events = events;
	}

	// ---------------------------------------------------------------- candidate

	public ComplaintRequestResponse create(UUID requesterKeycloakId, ComplaintRequestCreate body) {
		ComplaintRequest r = new ComplaintRequest();
		r.setRequesterKeycloakId(requesterKeycloakId);
		r.setSubject(body.subject());
		r.setDescription(body.description());
		if (body.followUpId() != null) {
			EmploymentFollowUp followUp = followUps.findById(body.followUpId())
					.orElseThrow(() -> new NotFoundException("Follow-up " + body.followUpId() + " not found"));
			if (!followUp.getCandidateId().equals(identity.candidateIdOf(requesterKeycloakId))) {
				throw new ForbiddenException("This follow-up is not yours");
			}
			if (followUp.getStatus() != FollowUpStatus.ACTIVE) {
				throw new ConflictException("You can only link an ACTIVE follow-up (hire confirmed, not closed)");
			}
			r.setFollowUp(followUp);
			r.setTargetRecruiterId(followUp.getRecruiterId());   // the company that hired this person
		} else {
			companies.requireCompany(body.targetRecruiterId());   // asks MS2
			r.setTargetRecruiterId(body.targetRecruiterId());
		}
		requireNotSentTwice(r);
		requests.save(r);
		events.publishEvent(ComplaintRequestSubmittedEvent.of(r.getId()));   // the agents get a notification
		return ComplaintMapper.toMine(r, null);
	}

	/** Ahmed follows his requests, and the status of the complaint opened from them. */
	@Transactional(readOnly = true)
	public List<ComplaintRequestResponse> myRequests(UUID requesterKeycloakId) {
		return requests.findByRequesterKeycloakIdOrderByCreatedAtDesc(requesterKeycloakId)
				.stream().map(r -> ComplaintMapper.toMine(r,
						complaints.findByComplaintRequest_Id(r.getId()).orElse(null))).toList();
	}

	// ---------------------------------------------------------------- agents / admin

	@Transactional(readOnly = true)
	public List<ComplaintRequestResponse> findAll(ComplaintRequestStatus status) {
		List<ComplaintRequest> list = (status == null)
				? requests.findAllByOrderByCreatedAtDesc()
				: requests.findByStatusOrderByCreatedAtAsc(status);
		return list.stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public ComplaintRequestResponse findById(UUID id) {
		return toResponse(get(id));
	}

	/** Nadia takes the request: SUBMITTED -> UNDER_REVIEW, she becomes the agent in charge. */
	public ComplaintRequestResponse review(UUID agentKeycloakId, UUID id) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		ComplaintRequest r = get(id);
		checkMove(r, ComplaintRequestStatus.UNDER_REVIEW);
		r.setStatus(ComplaintRequestStatus.UNDER_REVIEW);
		r.setAgent(agent);
		events.publishEvent(ReputationEvent.forCandidate("complaint-request.taken", id, r.getRequesterKeycloakId()));
		return toResponse(r);
	}

	/** The request is admissible: Nadia opens the OFFICIAL complaint. */
	public ComplaintResponse approve(UUID agentKeycloakId, UUID id, ApproveRequest body) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		ComplaintRequest r = get(id);
		checkMove(r, ComplaintRequestStatus.APPROVED);
		requireInCharge(r, agent);
		r.setStatus(ComplaintRequestStatus.APPROVED);

		Complaint c = new Complaint();
		c.setType(body.type());
		c.setComplaintRequest(r);        // 1 request <-> 0..1 complaint (unique column)
		c.setAgent(agent);               // the agent in charge
		c.setFollowUp(r.getFollowUp());  // same follow-up as the request, if any
		complaints.save(c);              // status OPEN, openedAt = now (see the entity)

		// Announce it. The RabbitMQ message is really sent AFTER the commit (see ComplaintEventPublisher)
		events.publishEvent(new ComplaintOpenedEvent(UUID.randomUUID(), ComplaintOpenedEvent.TYPE,
				ComplaintOpenedEvent.VERSION, c.getId(), r.getId(), r.getRequesterKeycloakId(),
				r.getTargetRecruiterId(), c.getType(), agent.getId(), c.getOpenedAt()));
		return ComplaintMapper.toResponse(c);
	}

	/** The request is not admissible: motivated refusal. */
	public ComplaintRequestResponse reject(UUID agentKeycloakId, UUID id, RejectRequest body) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		ComplaintRequest r = get(id);
		checkMove(r, ComplaintRequestStatus.REJECTED);
		requireInCharge(r, agent);
		r.setStatus(ComplaintRequestStatus.REJECTED);
		r.setRejectionReason(body.reason());
		events.publishEvent(ReputationEvent.forCandidate("complaint-request.rejected", id, r.getRequesterKeycloakId()));
		return toResponse(r);
	}

	// ---------------------------------------------------------------- helpers

	private ComplaintRequest get(UUID id) {
		return requests.findById(id).orElseThrow(() -> new NotFoundException("Complaint request " + id + " not found"));
	}

	private ComplaintRequestResponse toResponse(ComplaintRequest r) {
		Complaint complaint = complaints.findByComplaintRequest_Id(r.getId()).orElse(null);
		return ComplaintMapper.toResponse(r, complaint);
	}

	/** The same subject about the same company, while the first request is not finished. */
	private void requireNotSentTwice(ComplaintRequest r) {
		boolean twice = requests.findByRequesterKeycloakIdOrderByCreatedAtDesc(r.getRequesterKeycloakId()).stream()
				.filter(old -> old.getTargetRecruiterId().equals(r.getTargetRecruiterId()))
				.filter(old -> old.getSubject().trim().equalsIgnoreCase(r.getSubject().trim()))
				.anyMatch(this::isOpen);
		if (twice) {
			throw new ConflictException("You have already sent this request, and it is not finished");
		}
	}

	private boolean isOpen(ComplaintRequest r) {
		return switch (r.getStatus()) {
			case SUBMITTED, UNDER_REVIEW -> true;
			case REJECTED -> false;
			case APPROVED -> complaints.findByComplaintRequest_Id(r.getId())
					.map(c -> !c.getStatus().isClosed()).orElse(false);
		};
	}

	private void checkMove(ComplaintRequest r, ComplaintRequestStatus next) {
		if (!r.getStatus().canMoveTo(next)) {
			String hint = r.getStatus() == ComplaintRequestStatus.SUBMITTED ? " (take it first with /review)" : "";
			throw new ConflictException("A " + r.getStatus() + " request cannot become " + next + hint);
		}
	}

	/** Only the agent who took the request can decide on it. */
	private void requireInCharge(ComplaintRequest r, MediationAgent agent) {
		if (r.getAgent() == null || !r.getAgent().getId().equals(agent.getId())) {
			throw new ForbiddenException("This request is handled by another agent");
		}
	}
}
