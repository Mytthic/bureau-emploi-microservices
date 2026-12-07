package tn.bureauemploi.reputationservice.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/follow-ups (Nadia opens a follow-up by hand):
 * { "applicationId": "...", "candidateId": "...", "recruiterId": "...", "notes": "..." }
 * In step 8 the same thing is done automatically when MS3 sends "ApplicationAccepted".
 */
public record FollowUpRequest(
		@NotNull(message = "applicationId is required") UUID applicationId,
		@NotNull(message = "candidateId is required") UUID candidateId,
		@NotNull(message = "recruiterId is required") UUID recruiterId,
		@Size(max = 2000) String notes) {
}
