package tn.bureauemploi.reputationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.reputationservice.enums.ReviewStatus;
import tn.bureauemploi.reputationservice.enums.WorkLink;

/**
 * FULL view of a review: only for its author, the agents and the admin.
 * Includes the moderation note (why it was rejected) and the dispute reason.
 */
public record ReviewResponse(
		UUID id,
		UUID recruiterId,
		UUID authorKeycloakId,
		/** null for a review written before the names were stored. */
		String authorName,
		int rating,
		String comment,
		boolean authorVerified,
		ReviewStatus status,
		String moderationNote,
		String disputeReason,
		String recruiterResponse,
		LocalDateTime respondedAt,
		UUID agentId,
		LocalDateTime createdAt,
		/** Only for the agents and the admin, null for the author. */
		WorkLink workLink) {
}
