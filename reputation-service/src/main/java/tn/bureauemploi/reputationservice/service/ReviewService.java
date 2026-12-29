package tn.bureauemploi.reputationservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.client.CompanyDirectory;
import tn.bureauemploi.reputationservice.dto.DisputeRequest;
import tn.bureauemploi.reputationservice.dto.RecruiterReplyRequest;
import tn.bureauemploi.reputationservice.dto.ReviewModerationRequest;
import tn.bureauemploi.reputationservice.dto.ReviewPublicResponse;
import tn.bureauemploi.reputationservice.dto.ReviewRequest;
import tn.bureauemploi.reputationservice.dto.ReviewResponse;
import tn.bureauemploi.reputationservice.entity.CompanyReview;
import tn.bureauemploi.reputationservice.entity.MediationAgent;
import tn.bureauemploi.reputationservice.enums.ModerationDecision;
import tn.bureauemploi.reputationservice.enums.ReviewStatus;
import tn.bureauemploi.reputationservice.exception.BadRequestException;
import tn.bureauemploi.reputationservice.exception.ConflictException;
import tn.bureauemploi.reputationservice.exception.ForbiddenException;
import tn.bureauemploi.reputationservice.exception.NotFoundException;
import tn.bureauemploi.reputationservice.mapper.ReviewMapper;
import tn.bureauemploi.reputationservice.repository.CompanyReviewRepository;

/**
 * Business rules for company reviews.
 *
 * Main rules (from the MS5 spec):
 *  - a candidate posts a review, it stays PENDING (invisible) until Nadia checks it;
 *  - Nadia publishes it only if she verified the author's work link (authorVerified);
 *  - negative reviews have NO veto: the company can reply or dispute, but only Nadia decides;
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

	public ReviewService(CompanyReviewRepository reviews, AgentService agentService, CompanyDirectory companies) {
		this.reviews = reviews;
		this.agentService = agentService;
		this.companies = companies;
	}

	// ---------------------------------------------------------------- candidate

	/** CANDIDAT posts a review about a company. One review per candidate per company. */
	public ReviewResponse create(UUID authorKeycloakId, ReviewRequest request) {
		if (reviews.existsByRecruiterIdAndAuthorKeycloakId(request.recruiterId(), authorKeycloakId)) {
			throw new ConflictException("You have already reviewed this company");
		}
		companies.requireCompany(request.recruiterId());   // asks MS2
		CompanyReview review = new CompanyReview();
		review.setRecruiterId(request.recruiterId());
		review.setAuthorKeycloakId(authorKeycloakId);
		review.setRating(request.rating());
		review.setComment(request.comment());
		// status = PENDING and authorVerified = false by default (see the entity)
		return ReviewMapper.toFull(reviews.save(review));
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

	// ---------------------------------------------------------------- agent / admin

	/** All reviews, or only one status (e.g. PENDING = Nadia's moderation queue). */
	@Transactional(readOnly = true)
	public List<ReviewResponse> findAll(ReviewStatus status) {
		List<CompanyReview> list = (status == null)
				? reviews.findAllByOrderByCreatedAtDesc()
				: reviews.findByStatusOrderByCreatedAtAsc(status);
		return list.stream().map(ReviewMapper::toFull).toList();
	}

	@Transactional(readOnly = true)
	public ReviewResponse findById(UUID id) {
		return ReviewMapper.toFull(get(id));
	}

	/**
	 * Nadia decides on a PENDING review, or on a DISPUTED one (keep it or remove it).
	 * APPROVE -> PUBLISHED (only if the author is verified), REJECT -> REJECTED (note required).
	 */
	public ReviewResponse moderate(UUID agentKeycloakId, UUID reviewId, ReviewModerationRequest request) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		CompanyReview review = get(reviewId);

		if (request.decision() == ModerationDecision.APPROVE) {
			if (!request.authorVerified()) {
				throw new ConflictException(
						"A review can only be published once the author's work link is verified (authorVerified=true)");
			}
			moveTo(review, ReviewStatus.PUBLISHED);
		} else {
			if (request.note() == null || request.note().isBlank()) {
				throw new BadRequestException("A note is required to reject a review");
			}
			moveTo(review, ReviewStatus.REJECTED);
		}
		review.setAuthorVerified(request.authorVerified());
		review.setModerationNote(request.note());
		review.setAgent(agent);   // who moderated it (agent 0..1 <-> reviews 0..*)
		return ReviewMapper.toFull(review);
	}

	// ---------------------------------------------------------------- recruiter (= the company)

	/** The company contests a published review. It stays visible (DISPUTED) until Nadia decides.
	 *  Returns the PUBLIC view: the company must not learn who the author is. */
	public ReviewPublicResponse dispute(UUID recruiterKeycloakId, UUID reviewId, DisputeRequest request) {
		CompanyReview review = get(reviewId);
		requireOwnCompany(review, recruiterKeycloakId);
		moveTo(review, ReviewStatus.DISPUTED);
		review.setDisputeReason(request.reason());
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
		review.setRespondedAt(LocalDateTime.now());
		return ReviewMapper.toPublic(review);
	}

	// ---------------------------------------------------------------- helpers

	private CompanyReview get(UUID id) {
		return reviews.findById(id).orElseThrow(() -> new NotFoundException("Review " + id + " not found"));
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
