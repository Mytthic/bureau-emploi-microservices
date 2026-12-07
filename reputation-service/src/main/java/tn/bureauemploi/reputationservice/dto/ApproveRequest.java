package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.NotNull;
import tn.bureauemploi.reputationservice.enums.ComplaintType;

/** Body of POST /api/complaint-requests/{id}/approve : { "type": "WORKING_HOURS" } */
public record ApproveRequest(
		@NotNull(message = "type is required") ComplaintType type) {
}
