package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/complaint-requests/{id}/reject (motivated refusal):
 * { "reason": "Not admissible: ... You can send a new request with your payslips." }
 */
public record RejectRequest(
		@NotBlank(message = "reason is required") @Size(max = 1000) String reason) {
}
