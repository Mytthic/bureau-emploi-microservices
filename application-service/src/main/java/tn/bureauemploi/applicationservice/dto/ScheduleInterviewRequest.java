package tn.bureauemploi.applicationservice.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
		InterviewMode mode,

		/** Optional: your own meeting link (e.g. Google Meet). Empty = a Jitsi Meet link is created for VIDEO. */
		@Size(max = 500, message = "meetingLink must be at most 500 characters")
		@Pattern(regexp = "^https://\\S+$", message = "meetingLink must be an https:// link")
		String meetingLink,

		/** Required for an ON_SITE interview: the address (usually the workplace of the job offer). */
		@Size(max = 300, message = "location must be at most 300 characters")
		String location) {
}
