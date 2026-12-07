package tn.bureauemploi.reputationservice.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/complaint-requests (Ahmed asks Nadia for help):
 * { "targetRecruiterId": "...", "subject": "Working hours",
 *   "description": "I work 12 hours a day...", "followUpId": null }
 */
public record ComplaintRequestCreate(
		@NotNull(message = "targetRecruiterId is required") UUID targetRecruiterId,
		@NotBlank(message = "subject is required") @Size(max = 255) String subject,
		@NotBlank(message = "description is required") @Size(max = 4000) String description,
		/** Optional: the follow-up (after hiring) this problem is about. */
		UUID followUpId) {
}
