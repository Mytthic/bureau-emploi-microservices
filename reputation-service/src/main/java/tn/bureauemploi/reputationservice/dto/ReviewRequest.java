package tn.bureauemploi.reputationservice.dto;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/reviews (a candidate reviews a company):
 * { "recruiterId": "...", "rating": 4, "comment": "Good team but long hours" }
 * The author is NOT in the body: it is read from the token.
 */
public record ReviewRequest(
		@NotNull(message = "recruiterId is required") UUID recruiterId,
		@NotNull(message = "rating is required")
		@Min(value = 1, message = "rating must be between 1 and 5")
		@Max(value = 5, message = "rating must be between 1 and 5") Integer rating,
		@NotBlank(message = "comment is required") @Size(max = 2000) String comment) {
}
