package tn.bureauemploi.applicationservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.bureauemploi.applicationservice.entity.ApplicationStatus;

/**
 * Body of PATCH /api/applications/{id}/status (recruiter), e.g.
 * { "status": "SHORTLISTED", "comment": "Good profile" }
 */
public record UpdateStatusRequest(

		@NotNull(message = "status is required")
		ApplicationStatus status,

		@Size(max = 1000, message = "comment must be at most 1000 characters")
		String comment) {
}
