package tn.bureauemploi.reputationservice.service;

import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.client.CandidateDirectory;
import tn.bureauemploi.reputationservice.client.CompanyDirectory;
import tn.bureauemploi.reputationservice.client.IdentityLookup;
import tn.bureauemploi.reputationservice.dto.DisputeRequest;
import tn.bureauemploi.reputationservice.dto.ModerationRequest;
import tn.bureauemploi.reputationservice.dto.RecommendationRequest;
import tn.bureauemploi.reputationservice.dto.RecommendationResponse;
import tn.bureauemploi.reputationservice.dto.RecommendationView;
import tn.bureauemploi.reputationservice.entity.CandidateRecommendation;
import tn.bureauemploi.reputationservice.entity.MediationAgent;
import tn.bureauemploi.reputationservice.enums.ModerationDecision;
import tn.bureauemploi.reputationservice.enums.RecommendationStatus;
import tn.bureauemploi.reputationservice.exception.BadRequestException;
import tn.bureauemploi.reputationservice.exception.ConflictException;
import tn.bureauemploi.reputationservice.exception.ForbiddenException;
import tn.bureauemploi.reputationservice.exception.NotFoundException;
import tn.bureauemploi.reputationservice.mapper.RecommendationMapper;
import tn.bureauemploi.reputationservice.messaging.event.ReputationEvent;
import tn.bureauemploi.reputationservice.repository.CandidateRecommendationRepository;

/**
 * Business rules for professional recommendations (references) about candidates.
 *
 *  - written by a former employer (RECRUTEUR) or colleague (CANDIDAT), PENDING until Nadia checks it;
 *  - recruiters only see APPROVED ones: no public rating of people (data protection);
 *  - the candidate can see what is said about him and dispute an approved one;
 *  - while DISPUTED, it is hidden from recruiters until Nadia decides (protects the candidate).
 */
@Service
@Transactional
public class RecommendationService {

	private final CandidateRecommendationRepository recommendations;
	private final AgentService agentService;
	private final IdentityLookup identity;
	private final CandidateDirectory candidates;
	private final CompanyDirectory companies;
	private final ApplicationEventPublisher events;

	public RecommendationService(CandidateRecommendationRepository recommendations,
			AgentService agentService, IdentityLookup identity, CandidateDirectory candidates,
			CompanyDirectory companies, ApplicationEventPublisher events) {
		this.recommendations = recommendations;
		this.agentService = agentService;
		this.identity = identity;
		this.candidates = candidates;
		this.companies = companies;
		this.events = events;
	}

	/**
	 * CANDIDAT or RECRUTEUR writes a recommendation about a candidate: one per person, except if the
	 * first one was rejected. It is signed: the name (and the company of a recruiter) are saved with it.
	 */
	public RecommendationResponse create(UUID authorKeycloakId, String authorName, boolean recruiter,
			RecommendationRequest request) {
		if (request.candidateId().equals(identity.candidateIdOf(authorKeycloakId))) {
			throw new ConflictException("You cannot recommend yourself");
		}
		if (recommendations.existsByAuthorKeycloakIdAndCandidateIdAndStatusNot(authorKeycloakId,
				request.candidateId(), RecommendationStatus.REJECTED)) {
			throw new ConflictException("You have already recommended this person");
		}
		candidates.requireCandidate(request.candidateId());   // asks MS1
		CandidateRecommendation r = new CandidateRecommendation();
		r.setCandidateId(request.candidateId());
		r.setAuthorKeycloakId(authorKeycloakId);
		r.setAuthorName(authorName);
		r.setAuthorCompany(recruiter ? companies.nameOf(authorKeycloakId).orElse(null) : null);
		r.setProfessionalRelationship(request.professionalRelationship());
		r.setContent(request.content());
		r = recommendations.save(r);
		events.publishEvent(ReputationEvent.waiting("recommendation.submitted", r.getId()));
		return RecommendationMapper.toFull(r);
	}

	/** The recommendations I wrote (to follow their status). */
	@Transactional(readOnly = true)
	public List<RecommendationResponse> written(UUID authorKeycloakId) {
		return recommendations.findByAuthorKeycloakIdOrderByCreatedAtDesc(authorKeycloakId)
				.stream().map(RecommendationMapper::toFull).toList();
	}

	/** The candidate sees everything written about him (right of access). */
	@Transactional(readOnly = true)
	public List<RecommendationView> aboutMe(UUID keycloakUserId) {
		UUID candidateId = identity.candidateIdOf(keycloakUserId);
		return recommendations.findByCandidateIdOrderByCreatedAtDesc(candidateId)
				.stream().map(RecommendationMapper::toView).toList();
	}

	/** Recruiters, agents and admin: only APPROVED recommendations of a candidate. */
	@Transactional(readOnly = true)
	public List<RecommendationView> approvedFor(UUID candidateId) {
		// Later (rule B): only a recruiter who received an application from this candidate (MS3)
		return recommendations.findByCandidateIdAndStatusOrderByCreatedAtDesc(candidateId,
				RecommendationStatus.APPROVED).stream().map(RecommendationMapper::toView).toList();
	}

	/** Agents / admin: all, or one status (PENDING = moderation queue). */
	@Transactional(readOnly = true)
	public List<RecommendationResponse> findAll(RecommendationStatus status) {
		List<CandidateRecommendation> list = (status == null)
				? recommendations.findAllByOrderByCreatedAtDesc()
				: recommendations.findByStatusOrderByCreatedAtAsc(status);
		return list.stream().map(RecommendationMapper::toFull).toList();
	}

	/** Nadia approves or rejects a PENDING or DISPUTED recommendation. */
	public RecommendationResponse moderate(UUID agentKeycloakId, UUID id, ModerationRequest request) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		CandidateRecommendation r = get(id);
		boolean contested = r.getStatus() == RecommendationStatus.DISPUTED;
		if (request.decision() == ModerationDecision.APPROVE) {
			moveTo(r, RecommendationStatus.APPROVED);
		} else {
			if (request.note() == null || request.note().isBlank()) {
				throw new BadRequestException("A note is required to reject a recommendation");
			}
			moveTo(r, RecommendationStatus.REJECTED);
		}
		r.setModerationNote(request.note());
		r.setAgent(agent);
		boolean approved = r.getStatus() == RecommendationStatus.APPROVED;
		String routingKey = contested ? (approved ? "recommendation.kept" : "recommendation.removed")
				: (approved ? "recommendation.approved" : "recommendation.rejected");
		events.publishEvent(ReputationEvent.recommendation(routingKey, id, r.getCandidateId(), r.getAuthorKeycloakId()));
		return RecommendationMapper.toFull(r);
	}

	/** The candidate contests an APPROVED recommendation about HIMSELF. */
	public RecommendationView dispute(UUID keycloakUserId, UUID id, DisputeRequest request) {
		CandidateRecommendation r = get(id);
		if (!r.getCandidateId().equals(identity.candidateIdOf(keycloakUserId))) {
			throw new ForbiddenException("You can only dispute a recommendation about yourself");
		}
		if (r.getStatus() == RecommendationStatus.APPROVED && r.getDisputeReason() != null) {
			throw new ConflictException("An agent already checked this recommendation again and decided to keep it");
		}
		moveTo(r, RecommendationStatus.DISPUTED);
		r.setDisputeReason(request.reason());
		events.publishEvent(ReputationEvent.waiting("recommendation.disputed", id));
		return RecommendationMapper.toView(r);
	}

	private CandidateRecommendation get(UUID id) {
		return recommendations.findById(id)
				.orElseThrow(() -> new NotFoundException("Recommendation " + id + " not found"));
	}

	private void moveTo(CandidateRecommendation r, RecommendationStatus next) {
		if (!r.getStatus().canMoveTo(next)) {
			throw new ConflictException("A " + r.getStatus() + " recommendation cannot become " + next);
		}
		r.setStatus(next);
	}
}
