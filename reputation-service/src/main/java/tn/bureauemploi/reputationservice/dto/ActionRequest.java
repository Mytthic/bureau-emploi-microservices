package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.bureauemploi.reputationservice.enums.MediationActionType;

/**
 * Body of POST /api/complaints/{id}/actions (Nadia logs an intervention):
 * { "actionType": "CONTACT_RECRUITER", "description": "Called the company", "outcome": "..." }
 */
public record ActionRequest(
		@NotNull(message = "actionType is required") MediationActionType actionType,
		@NotBlank(message = "description is required") @Size(max = 4000) String description,
		@Size(max = 2000) String outcome) {
}
