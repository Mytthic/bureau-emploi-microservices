package tn.bureauemploi.trainingservice.exception;

import java.time.LocalDateTime;
import java.util.Map;

/** The JSON returned for every error (same shape as the other services). "fields" = validation errors only. */
public record ApiError(
		LocalDateTime timestamp,
		int status,
		String error,
		String message,
		String path,
		Map<String, String> fields) {
}
