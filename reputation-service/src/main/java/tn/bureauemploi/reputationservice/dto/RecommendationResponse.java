package tn.bureauemploi.reputationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.reputationservice.enums.RecommendationStatus;

/** Full view of a recommendation: for its author, the agents and the admin. */
public record RecommendationResponse(
		UUID id,
		UUID candidateId,
		UUID authorKeycloakId,
		String professionalRelationship,
		String content,
		RecommendationStatus status,
		String moderationNote,
		String disputeReason,
		UUID agentId,
		LocalDateTime createdAt,
		String authorName,
		String authorCompany) {
}
