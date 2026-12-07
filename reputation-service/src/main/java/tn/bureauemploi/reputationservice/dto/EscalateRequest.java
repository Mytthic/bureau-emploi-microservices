package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/complaints/{id}/escalate:
 * { "escalatedTo": "Labour inspectorate", "reason": "The company refuses any agreement" }
 */
public record EscalateRequest(
		@NotBlank(message = "escalatedTo is required") @Size(max = 255) String escalatedTo,
		@NotBlank(message = "reason is required") @Size(max = 4000) String reason) {
}
