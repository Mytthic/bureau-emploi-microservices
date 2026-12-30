package tn.bureauemploi.reputationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.reputationservice.enums.MediationActionType;

/** One logged intervention of the mediation. */
public record ActionResponse(
		UUID id,
		UUID complaintId,
		MediationActionType actionType,
		String description,
		LocalDateTime actionDate,
		String outcome,
		UUID agentKeycloakId,
		/** Null: the action was written by the administrator. */
		String agentName) {
}
