package tn.bureauemploi.applicationservice.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/applications.
 * The candidate is NOT in the body: it is read from the token (no one can apply for someone else).
 */
public record CreateApplicationRequest(

		@NotNull(message = "jobOfferId is required")
		UUID jobOfferId,

		@NotNull(message = "cvId is required")
		UUID cvId,

		@Size(max = 5000, message = "coverLetter must be at most 5000 characters")
		String coverLetter) {
}
