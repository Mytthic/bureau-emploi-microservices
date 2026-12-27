package tn.bureauemploi.applicationservice.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of PUT /api/applications/{id} (candidate): replaces the CV and the cover letter,
 * only while the application is still SUBMITTED (not yet examined by the recruiter).
 */
public record UpdateApplicationRequest(

		@NotNull(message = "cvId is required")
		UUID cvId,

		@Size(max = 5000, message = "coverLetter must be at most 5000 characters")
		String coverLetter) {
}
