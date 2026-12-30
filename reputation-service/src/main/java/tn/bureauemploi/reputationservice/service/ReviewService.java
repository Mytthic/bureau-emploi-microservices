package tn.bureauemploi.reputationservice.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.client.CompanyDirectory;
import tn.bureauemploi.reputationservice.client.IdentityLookup;
import tn.bureauemploi.reputationservice.dto.CompanyRating;
import tn.bureauemploi.reputationservice.dto.DisputeRequest;
import tn.bureauemploi.reputationservice.dto.RecruiterReplyRequest;
import tn.bureauemploi.reputationservice.dto.ReviewModerationRequest;
import tn.bureauemploi.reputationservice.dto.ReviewPublicResponse;
import tn.bureauemploi.reputationservice.dto.ReviewRequest;
import tn.bureauemploi.reputationservice.dto.ReviewResponse;
import tn.bureauemploi.reputationservice.dto.ReviewUpdate;
import tn.bureauemploi.reputationservice.entity.CompanyReview;
import tn.bureauemploi.reputationservice.entity.EmploymentFollowUp;
import tn.bureauemploi.reputationservice.entity.MediationAgent;
import tn.bureauemploi.reputationservice.enums.FollowUpStatus;
import tn.bureauemploi.reputationservice.enums.ModerationDecision;
import tn.bureauemploi.reputationservice.enums.ReviewStatus;
import tn.bureauemploi.reputationservice.enums.WorkLink;
import tn.bureauemploi.reputationservice.exception.BadRequestException;
import tn.bureauemploi.reputationservice.exception.ConflictException;
import tn.bureauemploi.reputationservice.exception.ForbiddenException;
import tn.bureauemploi.reputationservice.exception.NotFoundException;
import tn.bureauemploi.reputationservice.mapper.ReviewMapper;
import tn.bureauemploi.reputationservice.messaging.event.ReputationEvent;
import tn.bureauemploi.reputationservice.repository.CompanyReviewRepository;
import tn.bureauemploi.reputationservice.repository.EmploymentFollowUpRepository;

/**
 * Business rules for company reviews.
 *
 * Main rules (from the MS5 spec):
 *  - a candidate posts a review, it stays PENDING (invisible) until Nadia checks it;
 *  - Nadia publishes it only if she verified the author's work link (authorVerified);
 *  - negative reviews have NO veto: the company can reply or dispute, but only Nadia decides;
 *  - a rejected review can be corrected by its author: it goes back to the agents;
 *  - the company can contest a review once: after "keep it", the decision is final;
 *  - there is no delete endpoint at all: a review can only be REJECTED, with a reason.
 */
@Service
@Transactional
public class ReviewService {

	/** What the public can see: published reviews, and disputed ones while Nadia re-checks them. */
	private static final List<ReviewStatus> VISIBLE = List.of(ReviewStatus.PUBLISHED, ReviewStatus.DISPUTED);

	private final CompanyReviewRepository reviews;
	private final AgentService agentService;
	private final CompanyDirectory companies;
	private final EmploymentFollowUpRepository followUps;
	private final IdentityLookup identity;
	private final ApplicationEventPublisher events;

	public ReviewService(CompanyReviewRepository reviews, AgentService agentService, CompanyDirectory companies,
			EmploymentFollowUpRepository followUps, IdentityLookup identity, ApplicationEventPublisher events) {
		this.reviews = reviews;
		this.agentService = agentService;
		this.companies = companies;
		this.followUps = followUps;
		this.identity = identity;
		this.events = events;
	}

	// ---------------------------------------------------------------- candidate

	/** CANDIDAT posts a review about a company. One review per candidate per company. */
	public ReviewResponse create(UUID authorKeycloakId, String authorName, ReviewRequest request) {
		if (reviews.existsByRecruiterIdAndAuthorKeycloakId(request.recruiterId(), authorKeycloakId)) {
			throw new ConflictException("You have already reviewed this company");
		}
		companies.requireCompany(request.recruiterId());   // asks MS2
		CompanyReview review = new CompanyReview();
		review.setRecruiterId(request.recruiterId());
		review.setAuthorKeycloakId(authorKeycloakId);
		review.setAuthorName(authorName);
		review.setRating(request.rating());
		review.setComment(request.comment());
		// status = PENDING and authorVerified = false by default (see the entity)
		review = reviews.save(review);
		events.publishEvent(ReputationEvent.waiting("review.submitted", review.getId()));
		return ReviewMapper.toFull(review);
	}

	/** The author corrects a review that is not public (waiting or rejected). Nadia checks the new text. */
	public ReviewResponse update(UUID authorKeycloakId, UUID reviewId, ReviewUpdate request) {
		CompanyReview review = get(reviewId);
		if (!review.getAuthorKeycloakId().equals(authorKeycloakId)) {
			throw new ForbiddenException("This review is not yours");
		}
		if (review.getStatus() != ReviewStatus.PENDING) {
			moveTo(review, ReviewStatus.PENDING);
			// a new text: the old decision, the old dispute and the old reply are no longer about it
			review.setAuthorVerified(false);
			review.setModerationNote(null);
			review.setDisputeReason(null);
			review.setRecruiterResponse(null);
			review.setRespondedAt(null);
			review.setAgent(null);
			events.publishEvent(ReputationEvent.waiting("review.submitted", reviewId));
		}
		review.setRating(request.rating());
		review.setComment(request.comment());
		return ReviewMapper.toFull(review);
	}

	@Transactional(readOnly = true)
	public List<ReviewResponse> myReviews(UUID authorKeycloakId) {
		return reviews.findByAuthorKeycloakIdOrderByCreatedAtDesc(authorKeycloakId)
				.stream().map(ReviewMapper::toFull).toList();
	}

	// ---------------------------------------------------------------- everyone

	/** Reviews of a company as everyone sees them (public view, no author id). */
	@Transactional(readOnly = true)
	public List<ReviewPublicResponse> companyReviews(UUID recruiterId) {
		return reviews.findByRecruiterIdAndStatusInOrderByCreatedAtDesc(recruiterId, VISIBLE)
				.stream().map(ReviewMapper::toPublic).toList();
	}

	/** The average of every company that has visible reviews. */
	@Transactional(readOnly = true)
	public List<CompanyRating> ratings() {
		return reviews.ratings(VISIBLE);
	}

	// ---------------------------------------------------------------- agent / admin

	/** All reviews, or only one status (e.g. PENDING = Nadia's moderation queue). */
	@Transactional(readOnly = true)
	public List<ReviewResponse> findAll(ReviewStatus status) {
		List<CompanyReview> list = (status == null)
				? reviews.findAllByOrderByCreatedAtDesc()
				: reviews.findByStatusOrderByCreatedAtAsc(status);
		Set<UUID> authors = list.stream().map(r -> identity.candidateIdOf(r.getAuthorKeycloakId()))
				.collect(Collectors.toSet());
		Map<UUID, List<EmploymentFollowUp>> jobs = followUps.findByCandidateIdIn(authors).stream()
				.collect(Collectors.groupingBy(EmploymentFollowUp::getCandidateId));
		return list.stream().map(r -> ReviewMapper.toFull(r,
				workLink(r, jobs.getOrDefault(identity.candidateIdOf(r.getAuthorKeycloakId()), List.of())))).toList();
	}

	@Transactional(readOnly = true)
	public ReviewResponse findById(UUID id) {
		CompanyReview review = get(id);
		return ReviewMapper.toFull(review, workLink(review));
	}

	/**
	 * Nadia decides on a PENDING review, or on a DISPUTED one (keep it or remove it).
	 * APPROVE -> PUBLISHED (only if the author is verified; without a hire confirmed on this
	 * website, the note must say how it was verified), REJECT -> REJECTED (note required).
	 */
	public ReviewResponse moderate(UUID agentKeycloakId, UUID reviewId, ReviewModerationRequest request) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		CompanyReview review = get(reviewId);
		boolean contested = review.getStatus() == ReviewStatus.DISPUTED;

		if (request.decision() == ModerationDecision.APPROVE) {
			if (!request.authorVerified()) {
				throw new ConflictException(
						"A review can only be published once the author's work link is verified (authorVerified=true)");
			}
			if (review.getStatus() == ReviewStatus.PENDING && isBlank(request.note())
					&& workLink(review) != WorkLink.HIRE_CONFIRMED) {
				throw new BadRequestException("No confirmed hire at this company: write in the note how you checked it");
			}
			moveTo(review, ReviewStatus.PUBLISHED);
		} else {
			if (isBlank(request.note())) {
				throw new BadRequestException("A note is required to reject a review");
			}
			moveTo(review, ReviewStatus.REJECTED);
		}
		review.setAuthorVerified(request.authorVerified());
		review.setModerationNote(request.note());
		review.setAgent(agent);   // who moderated it (agent 0..1 <-> reviews 0..*)
		boolean visible = review.getStatus() == ReviewStatus.PUBLISHED;
		tell(contested ? (visible ? "review.kept" : "review.removed") : (visible ? "review.published" : "review.rejected"),
				review);
		return ReviewMapper.toFull(review, workLink(review));
	}

	// ---------------------------------------------------------------- recruiter (= the company)

	/** The company contests a published review. It stays visible (DISPUTED) until Nadia decides.
	 *  Returns the PUBLIC view: the company must not learn who the author is. */
	public ReviewPublicResponse dispute(UUID recruiterKeycloakId, UUID reviewId, DisputeRequest request) {
		CompanyReview review = get(reviewId);
		requireOwnCompany(review, recruiterKeycloakId);
		if (review.getStatus() == ReviewStatus.PUBLISHED && review.getDisputeReason() != null) {
			throw new ConflictException("An agent already checked this review again and decided to keep it");
		}
		moveTo(review, ReviewStatus.DISPUTED);
		review.setDisputeReason(request.reason());
		events.publishEvent(ReputationEvent.waiting("review.disputed", reviewId));
		return ReviewMapper.toPublic(review);
	}

	/** The company's public "right to reply" on a visible review (can be updated). */
	public ReviewPublicResponse reply(UUID recruiterKeycloakId, UUID reviewId, RecruiterReplyRequest request) {
		CompanyReview review = get(reviewId);
		requireOwnCompany(review, recruiterKeycloakId);
		if (!VISIBLE.contains(review.getStatus())) {
			throw new ConflictException("You can only reply to a published review");
		}
		review.setRecruiterResponse(request.response());
		tell("review.replied", review);
		review.setRespondedAt(LocalDateTime.now());
		return ReviewMapper.toPublic(review);
	}

	// ---------------------------------------------------------------- helpers

	/** The author and the company get a notification (the company does not learn who the author is). */
	private void tell(String routingKey, CompanyReview review) {
		events.publishEvent(ReputationEvent.review(routingKey, review.getId(), review.getAuthorKeycloakId(),
				review.getRecruiterId()));
	}

	private CompanyReview get(UUID id) {
		return reviews.findById(id).orElseThrow(() -> new NotFoundException("Review " + id + " not found"));
	}

	private WorkLink workLink(CompanyReview review) {
		return workLink(review, followUps.findByCandidateIdIn(
				Set.of(identity.candidateIdOf(review.getAuthorKeycloakId()))));
	}

	/** The best answer of the follow-ups of the author in this company. */
	private static WorkLink workLink(CompanyReview review, List<EmploymentFollowUp> jobs) {
		return jobs.stream().filter(f -> f.getRecruiterId().equals(review.getRecruiterId())).map(f -> {
			if (f.getHireConfirmedAt() != null) {
				return WorkLink.HIRE_CONFIRMED;
			}
			return f.getStatus() == FollowUpStatus.CLOSED ? WorkLink.DID_NOT_START : WorkLink.HIRE_NOT_CONFIRMED;
		}).min(Comparator.naturalOrder()).orElse(WorkLink.NONE);   // the order of the enum: best first
	}

	private static boolean isBlank(String text) {
		return text == null || text.isBlank();
	}

	/** recruiterId = the Keycloak id of the company's recruiter, so we can compare it with the caller. */
	private void requireOwnCompany(CompanyReview review, UUID recruiterKeycloakId) {
		if (!review.getRecruiterId().equals(recruiterKeycloakId)) {
			throw new ForbiddenException("This review is about another company");
		}
	}

	/** Changes the status only if the move is allowed (see ReviewStatus.canMoveTo), otherwise 409. */
	private void moveTo(CompanyReview review, ReviewStatus next) {
		if (!review.getStatus().canMoveTo(next)) {
			throw new ConflictException("A " + review.getStatus() + " review cannot become " + next);
		}
		review.setStatus(next);
	}
}
