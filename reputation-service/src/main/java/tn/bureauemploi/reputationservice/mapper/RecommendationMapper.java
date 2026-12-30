package tn.bureauemploi.reputationservice.mapper;

import tn.bureauemploi.reputationservice.dto.RecommendationResponse;
import tn.bureauemploi.reputationservice.dto.RecommendationView;
import tn.bureauemploi.reputationservice.entity.CandidateRecommendation;
import tn.bureauemploi.reputationservice.enums.RecommendationStatus;

/** Converts CandidateRecommendation into the limited or the full DTO. */
public final class RecommendationMapper {

	private RecommendationMapper() {
	}

	public static RecommendationView toView(CandidateRecommendation r) {
		return new RecommendationView(r.getId(), r.getCandidateId(), r.getProfessionalRelationship(),
				r.getContent(), r.getStatus(), r.getCreatedAt(), r.getAuthorName(), r.getAuthorCompany(),
				r.getStatus() == RecommendationStatus.APPROVED && r.getDisputeReason() != null);
	}

	public static RecommendationResponse toFull(CandidateRecommendation r) {
		return new RecommendationResponse(r.getId(), r.getCandidateId(), r.getAuthorKeycloakId(),
				r.getProfessionalRelationship(), r.getContent(), r.getStatus(), r.getModerationNote(),
				r.getDisputeReason(), r.getAgent() == null ? null : r.getAgent().getId(), r.getCreatedAt(),
				r.getAuthorName(), r.getAuthorCompany());
	}
}
