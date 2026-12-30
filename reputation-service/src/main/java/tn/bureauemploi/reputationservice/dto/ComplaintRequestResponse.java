package tn.bureauemploi.reputationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.reputationservice.enums.ComplaintRequestStatus;
import tn.bureauemploi.reputationservice.enums.ComplaintStatus;

/**
 * A complaint request, as seen by its author (Ahmed) and by the agents.
 * complaintId / complaintStatus are filled once Nadia opened the official complaint,
 * so Ahmed can follow where his case is (without seeing the confidential details).
 */
public record ComplaintRequestResponse(
		UUID id,
		UUID requesterKeycloakId,
		UUID targetRecruiterId,
		String subject,
		String description,
		ComplaintRequestStatus status,
		String rejectionReason,
		UUID followUpId,
		UUID agentId,
		String agentName,
		LocalDateTime createdAt,
		UUID complaintId,
		ComplaintStatus complaintStatus,
		/** How it ended (or why it was escalated). Only for the candidate, null in the list of the agents. */
		String resolution,
		String escalatedTo) {
}
