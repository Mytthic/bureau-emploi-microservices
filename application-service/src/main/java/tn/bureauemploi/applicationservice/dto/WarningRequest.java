package tn.bureauemploi.applicationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/applications/{id}/warning (ADMIN): why the application is warned (shown to the candidate). */
public record WarningRequest(

		@NotBlank(message = "reason is required")
		@Size(max = 1000, message = "reason must be at most 1000 characters")
		String reason) {
}
