package tn.bureauemploi.reputationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.reputationservice.enums.RecommendationStatus;

/**
 * Limited view of a recommendation, for recruiters and for the candidate himself.
 * With the name of the author, but no id and no internal notes.
 */
public record RecommendationView(
		UUID id,
		UUID candidateId,
		String professionalRelationship,
		String content,
		RecommendationStatus status,
		LocalDateTime createdAt,
		String authorName,
		String authorCompany,
		/** The candidate contested it and an agent decided to keep it: it cannot be contested again. */
		boolean keptAfterDispute) {
}
