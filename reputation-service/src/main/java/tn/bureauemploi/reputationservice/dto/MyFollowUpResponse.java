package tn.bureauemploi.reputationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.reputationservice.enums.FollowUpStatus;

/** What the candidate sees of a follow-up: never the notes, they are for the agents. */
public record MyFollowUpResponse(
		UUID id,
		UUID recruiterId,
		FollowUpStatus status,
		LocalDateTime hireConfirmedAt,
		String agentName,
		LocalDateTime createdAt,
		/** Has the candidate already written a review about this company? */
		boolean reviewed) {
}
