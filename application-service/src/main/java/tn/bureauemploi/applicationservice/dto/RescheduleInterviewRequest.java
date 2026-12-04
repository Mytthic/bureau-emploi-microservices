package tn.bureauemploi.applicationservice.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import tn.bureauemploi.applicationservice.entity.InterviewMode;

/**
 * Body of PATCH /api/interviews/{id}/reschedule (recruiter).
 * scheduledAt is required; durationMinutes and mode are optional (kept if absent).
 */
public record RescheduleInterviewRequest(

		@NotNull(message = "scheduledAt is required")
		@Future(message = "scheduledAt must be in the future")
		LocalDateTime scheduledAt,

		@Min(value = 1, message = "durationMinutes must be at least 1")
		@Max(value = 480, message = "durationMinutes must be at most 480 (8 hours)")
		Integer durationMinutes,

		InterviewMode mode) {
}
