package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of a dispute (contest): { "reason": "This review is false because..." } */
public record DisputeRequest(
		@NotBlank(message = "reason is required") @Size(max = 1000) String reason) {
}
