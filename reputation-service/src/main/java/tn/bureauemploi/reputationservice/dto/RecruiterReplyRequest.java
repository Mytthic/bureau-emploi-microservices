package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/reviews/{id}/response: the company's public reply. */
public record RecruiterReplyRequest(
		@NotBlank(message = "response is required") @Size(max = 2000) String response) {
}
