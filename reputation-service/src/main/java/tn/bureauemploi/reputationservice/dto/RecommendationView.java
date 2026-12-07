package tn.bureauemploi.reputationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.reputationservice.enums.RecommendationStatus;

/**
 * Limited view of a recommendation, for recruiters and for the candidate himself.
 * No author id, no internal notes.
 */
public record RecommendationView(
		UUID id,
		UUID candidateId,
		String professionalRelationship,
		String content,
		RecommendationStatus status,
		LocalDateTime createdAt) {
}
