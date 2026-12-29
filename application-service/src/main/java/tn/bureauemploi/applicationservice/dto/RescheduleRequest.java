package tn.bureauemploi.applicationservice.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/interviews/{id}/reschedule-request (candidate): asks the recruiter for another date.
 * Both fields are optional: { "reason": "I have an exam that day", "proposedAt": "2027-01-05T14:00:00" }
 */
public record RescheduleRequest(

		@Size(max = 1000, message = "reason must be at most 1000 characters")
		String reason,

		@Future(message = "proposedAt must be in the future")
		LocalDateTime proposedAt) {
}
