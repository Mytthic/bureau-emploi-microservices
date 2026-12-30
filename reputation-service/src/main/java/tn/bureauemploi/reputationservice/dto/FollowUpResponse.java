package tn.bureauemploi.reputationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.reputationservice.enums.FollowUpStatus;

/** A follow-up after hiring. */
public record FollowUpResponse(
		UUID id,
		UUID applicationId,
		UUID candidateId,
		UUID recruiterId,
		FollowUpStatus status,
		LocalDateTime hireConfirmedAt,
		String notes,
		UUID agentId,
		String agentName,
		LocalDateTime createdAt) {
}
