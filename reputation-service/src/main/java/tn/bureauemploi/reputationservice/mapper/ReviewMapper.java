package tn.bureauemploi.reputationservice.mapper;

import tn.bureauemploi.reputationservice.dto.ReviewPublicResponse;
import tn.bureauemploi.reputationservice.dto.ReviewResponse;
import tn.bureauemploi.reputationservice.entity.CompanyReview;
import tn.bureauemploi.reputationservice.enums.ReviewStatus;
import tn.bureauemploi.reputationservice.enums.WorkLink;

/** Converts CompanyReview into the public or the full DTO. */
public final class ReviewMapper {

	private ReviewMapper() {
	}

	public static ReviewPublicResponse toPublic(CompanyReview r) {
		return new ReviewPublicResponse(r.getId(), r.getRecruiterId(), r.getRating(), r.getComment(),
				r.isAuthorVerified(), r.getStatus(), r.getRecruiterResponse(), r.getRespondedAt(),
				r.getCreatedAt(), r.getStatus() == ReviewStatus.PUBLISHED && r.getDisputeReason() != null);
	}

	/** For the author. */
	public static ReviewResponse toFull(CompanyReview r) {
		return toFull(r, null);
	}

	/** For the agents and the admin, with what we know about the author and this company. */
	public static ReviewResponse toFull(CompanyReview r, WorkLink workLink) {
		return new ReviewResponse(r.getId(), r.getRecruiterId(), r.getAuthorKeycloakId(), r.getAuthorName(), r.getRating(),
				r.getComment(), r.isAuthorVerified(), r.getStatus(), r.getModerationNote(),
				r.getDisputeReason(), r.getRecruiterResponse(), r.getRespondedAt(),
				r.getAgent() == null ? null : r.getAgent().getId(),
				r.getCreatedAt(), workLink);
	}
}
