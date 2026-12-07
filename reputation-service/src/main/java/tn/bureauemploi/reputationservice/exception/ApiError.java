package tn.bureauemploi.reputationservice.exception;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * The JSON body returned for every error, so the frontend always gets the same shape:
 * { "timestamp": ..., "status": 404, "error": "Not Found", "message": "...", "path": "/api/...", "fields": {...} }
 * "fields" is only filled for validation errors (which field is wrong and why).
 */
public record ApiError(
		LocalDateTime timestamp,
		int status,
		String error,
		String message,
		String path,
		Map<String, String> fields) {
}
