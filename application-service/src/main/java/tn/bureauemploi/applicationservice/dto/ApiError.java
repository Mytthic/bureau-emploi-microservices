package tn.bureauemploi.applicationservice.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Same JSON for every error, e.g.
 * { "status": 409, "error": "Conflict", "message": "You have already applied to this job offer.", ... }
 * fieldErrors is filled only for validation errors (400).
 */
public record ApiError(
		LocalDateTime timestamp,
		int status,
		String error,
		String message,
		String path,
		Map<String, String> fieldErrors) {
}
