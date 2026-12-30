package tn.bureauemploi.reputationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.reputationservice.enums.ComplaintStatus;
import tn.bureauemploi.reputationservice.enums.ComplaintType;

/** An official complaint (confidential: only its agent and the admin can read it). */
public record ComplaintResponse(
		UUID id,
		ComplaintType type,
		ComplaintStatus status,
		LocalDateTime openedAt,
		LocalDateTime closedAt,
		String resolution,
		String escalatedTo,
		UUID complaintRequestId,
		UUID requesterKeycloakId,
		UUID targetRecruiterId,
		String subject,
		UUID agentId,
		String agentName,
		UUID followUpId) {
}
