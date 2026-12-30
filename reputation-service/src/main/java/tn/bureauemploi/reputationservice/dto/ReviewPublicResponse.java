package tn.bureauemploi.reputationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.reputationservice.enums.ReviewStatus;

/**
 * PUBLIC view of a review (what everyone sees on a company page).
 * It hides the author's id and Nadia's internal notes (data protection).
 */
public record ReviewPublicResponse(
		UUID id,
		UUID recruiterId,
		int rating,
		String comment,
		boolean authorVerified,
		ReviewStatus status,
		String recruiterResponse,
		LocalDateTime respondedAt,
		LocalDateTime createdAt,
		/** The company contested it and an agent decided to keep it: it cannot be contested again. */
		boolean keptAfterDispute) {
}
