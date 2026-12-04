package tn.bureauemploi.applicationservice.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import tn.bureauemploi.applicationservice.entity.InterviewMode;

/**
 * Body of POST /api/applications/{id}/interviews (recruiter), e.g.
 * { "scheduledAt": "2026-12-10T10:00:00", "durationMinutes": 45, "mode": "VIDEO" }
 */
public record ScheduleInterviewRequest(

		@NotNull(message = "scheduledAt is required")
		@Future(message = "scheduledAt must be in the future")
		LocalDateTime scheduledAt,

		@NotNull(message = "durationMinutes is required")
		@Min(value = 1, message = "durationMinutes must be at least 1")
		@Max(value = 480, message = "durationMinutes must be at most 480 (8 hours)")
		Integer durationMinutes,

		@NotNull(message = "mode is required (ON_SITE, VIDEO or PHONE)")
		InterviewMode mode) {
}
