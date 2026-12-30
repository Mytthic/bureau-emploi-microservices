package tn.bureauemploi.reputationservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.client.IdentityLookup;
import tn.bureauemploi.reputationservice.dto.FollowUpRequest;
import tn.bureauemploi.reputationservice.dto.FollowUpResponse;
import tn.bureauemploi.reputationservice.dto.MyFollowUpResponse;
import tn.bureauemploi.reputationservice.dto.NotesRequest;
import tn.bureauemploi.reputationservice.entity.CompanyReview;
import tn.bureauemploi.reputationservice.entity.EmploymentFollowUp;
import tn.bureauemploi.reputationservice.entity.MediationAgent;
import tn.bureauemploi.reputationservice.enums.FollowUpStatus;
import tn.bureauemploi.reputationservice.exception.ConflictException;
import tn.bureauemploi.reputationservice.exception.ForbiddenException;
import tn.bureauemploi.reputationservice.exception.NotFoundException;
import tn.bureauemploi.reputationservice.mapper.FollowUpMapper;
import tn.bureauemploi.reputationservice.messaging.event.ReputationEvent;
import tn.bureauemploi.reputationservice.repository.CompanyReviewRepository;
import tn.bureauemploi.reputationservice.repository.EmploymentFollowUpRepository;

/**
 * Follow-up of a candidate after being hired.
 *
 *   PENDING_CONFIRMATION  (application ACCEPTED in MS3, but that does NOT prove the real hire)
 *        -> confirm-hire -> ACTIVE (hireConfirmedAt is set, Nadia follows the person)
 *        -> close        -> CLOSED
 *   PENDING_CONFIRMATION -> not-started -> CLOSED without hireConfirmedAt (the person never started)
 *
 * Rule from the spec: "Application ACCEPTED n'atteste pas l'embauche effective;
 * vérifier hireConfirmedAt avant suivi actif."
 */
@Service
@Transactional
public class FollowUpService {

	private final EmploymentFollowUpRepository followUps;
	private final AgentService agentService;
	private final IdentityLookup identity;
	private final CompanyReviewRepository reviews;
	private final ApplicationEventPublisher events;

	public FollowUpService(EmploymentFollowUpRepository followUps, AgentService agentService,
			IdentityLookup identity, CompanyReviewRepository reviews, ApplicationEventPublisher events) {
		this.followUps = followUps;
		this.agentService = agentService;
		this.identity = identity;
		this.reviews = reviews;
		this.events = events;
	}

	/** Nadia opens a follow-up by hand; she is the agent in charge. */
	public FollowUpResponse create(UUID agentKeycloakId, FollowUpRequest body) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		if (followUps.existsByApplicationId(body.applicationId())) {
			throw new ConflictException("A follow-up already exists for this application");
		}
		EmploymentFollowUp f = newFollowUp(body.applicationId(), body.candidateId(), body.recruiterId());
		f.setNotes(body.notes());
		f.setAgent(agent);
		return FollowUpMapper.toResponse(followUps.save(f));
	}

	/**
	 * Called by the RabbitMQ listener (step 8) when MS3 says an application is ACCEPTED.
	 * Idempotent: if the same event arrives twice, nothing new is created.
	 * No agent yet: the first agent who confirms the hire takes it.
	 */
	public Optional<FollowUpResponse> openFromAcceptedApplication(UUID applicationId, UUID candidateId,
			UUID recruiterId) {
		if (followUps.existsByApplicationId(applicationId)) {
			return Optional.empty();
		}
		return Optional.of(FollowUpMapper.toResponse(
				followUps.save(newFollowUp(applicationId, candidateId, recruiterId))));
	}

	@Transactional(readOnly = true)
	public List<FollowUpResponse> findAll(FollowUpStatus status) {
		List<EmploymentFollowUp> list = (status == null)
				? followUps.findAllByOrderByCreatedAtDesc()
				: followUps.findByStatusOrderByCreatedAtAsc(status);
		return list.stream().map(FollowUpMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public FollowUpResponse findById(UUID id) {
		return FollowUpMapper.toResponse(get(id));
	}

	/** The candidate sees his own follow-ups (to link a complaint request to one). */
	@Transactional(readOnly = true)
	public List<MyFollowUpResponse> mine(UUID keycloakUserId) {
		Set<UUID> reviewed = reviews.findByAuthorKeycloakIdOrderByCreatedAtDesc(keycloakUserId).stream()
				.map(CompanyReview::getRecruiterId).collect(Collectors.toSet());
		return followUps.findByCandidateIdOrderByCreatedAtDesc(identity.candidateIdOf(keycloakUserId))
				.stream().map(f -> FollowUpMapper.toMine(f, reviewed.contains(f.getRecruiterId()))).toList();
	}

	/** Nadia checked that the person really started the job: the follow-up becomes ACTIVE. */
	public FollowUpResponse confirmHire(UUID agentKeycloakId, UUID id, NotesRequest body) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		EmploymentFollowUp f = get(id);
		if (f.getAgent() == null) {
			f.setAgent(agent);   // created by the event without agent: the first agent takes it
		}
		requireInCharge(f, agent);
		moveTo(f, FollowUpStatus.ACTIVE);
		f.setHireConfirmedAt(LocalDateTime.now());
		events.publishEvent(ReputationEvent.forCandidate("follow-up.confirmed", id, f.getCandidateId()));
		addNotes(f, body);
		return FollowUpMapper.toResponse(f);
	}

	/** The company accepted, but the person never came to work: nothing to follow. */
	public FollowUpResponse notStarted(UUID agentKeycloakId, UUID id, NotesRequest body) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		EmploymentFollowUp f = get(id);
		if (f.getAgent() == null) {
			f.setAgent(agent);
		}
		requireInCharge(f, agent);
		if (f.getStatus() != FollowUpStatus.PENDING_CONFIRMATION) {
			throw new ConflictException("The hire is already confirmed, or this follow-up is closed");
		}
		f.setStatus(FollowUpStatus.CLOSED);
		addNotes(f, body);
		return FollowUpMapper.toResponse(f);
	}

	public FollowUpResponse close(UUID agentKeycloakId, UUID id, NotesRequest body) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		EmploymentFollowUp f = get(id);
		requireInCharge(f, agent);
		moveTo(f, FollowUpStatus.CLOSED);
		addNotes(f, body);
		return FollowUpMapper.toResponse(f);
	}

	// ---------------------------------------------------------------- helpers

	private EmploymentFollowUp newFollowUp(UUID applicationId, UUID candidateId, UUID recruiterId) {
		EmploymentFollowUp f = new EmploymentFollowUp();
		f.setApplicationId(applicationId);
		f.setCandidateId(candidateId);
		f.setRecruiterId(recruiterId);
		return f;   // status PENDING_CONFIRMATION by default
	}

	private EmploymentFollowUp get(UUID id) {
		return followUps.findById(id).orElseThrow(() -> new NotFoundException("Follow-up " + id + " not found"));
	}

	private void requireInCharge(EmploymentFollowUp f, MediationAgent agent) {
		if (f.getAgent() == null || !f.getAgent().getId().equals(agent.getId())) {
			throw new ForbiddenException("This follow-up is handled by another agent");
		}
	}

	private void moveTo(EmploymentFollowUp f, FollowUpStatus next) {
		if (!f.getStatus().canMoveTo(next)) {
			String hint = f.getStatus() == FollowUpStatus.PENDING_CONFIRMATION ? " (confirm the hire first)" : "";
			throw new ConflictException("A " + f.getStatus() + " follow-up cannot become " + next + hint);
		}
		f.setStatus(next);
	}

	/** Adds the new note under the previous ones (keeps the history). */
	private void addNotes(EmploymentFollowUp f, NotesRequest body) {
		if (body == null || body.notes() == null || body.notes().isBlank()) {
			return;
		}
		String line = "[" + LocalDateTime.now().withNano(0) + "] " + body.notes();
		f.setNotes(f.getNotes() == null ? line : f.getNotes() + "\n" + line);
	}
}
