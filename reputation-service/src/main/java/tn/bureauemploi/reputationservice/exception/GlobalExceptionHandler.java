package tn.bureauemploi.reputationservice.exception;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Catches the exceptions thrown by ANY controller or service and turns them
 * into a clean JSON error with the right HTTP status (instead of a 500 with a stack trace).
 *
 * Note: 401 (no token) and 403 (wrong role) are handled by Spring Security itself.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(NotFoundException.class)
	public ResponseEntity<ApiError> notFound(NotFoundException ex, HttpServletRequest req) {
		return build(HttpStatus.NOT_FOUND, ex.getMessage(), req, null);
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ApiError> conflict(ConflictException ex, HttpServletRequest req) {
		return build(HttpStatus.CONFLICT, ex.getMessage(), req, null);
	}

	@ExceptionHandler(ForbiddenException.class)
	public ResponseEntity<ApiError> forbidden(ForbiddenException ex, HttpServletRequest req) {
		return build(HttpStatus.FORBIDDEN, ex.getMessage(), req, null);
	}

	@ExceptionHandler(BadRequestException.class)
	public ResponseEntity<ApiError> badRequest(BadRequestException ex, HttpServletRequest req) {
		return build(HttpStatus.BAD_REQUEST, ex.getMessage(), req, null);
	}

	@ExceptionHandler(ServiceUnavailableException.class)
	public ResponseEntity<ApiError> unavailable(ServiceUnavailableException ex, HttpServletRequest req) {
		return build(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), req, null);
	}

	/** @Valid failed on a request body: return 400 with the list of wrong fields. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex, HttpServletRequest req) {
		Map<String, String> fields = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(e -> fields.put(e.getField(), e.getDefaultMessage()));
		return build(HttpStatus.BAD_REQUEST, "Validation failed", req, fields);
	}

	/** Body is not valid JSON, or a value has the wrong type (e.g. "abc" for a boolean). */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
		return build(HttpStatus.BAD_REQUEST, "Malformed JSON body", req, null);
	}

	/** A path variable has the wrong format, e.g. /api/agents/not-a-uuid */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiError> badParam(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
		return build(HttpStatus.BAD_REQUEST, "Invalid value for '" + ex.getName() + "'", req, null);
	}

	private ResponseEntity<ApiError> build(HttpStatus status, String message,
			HttpServletRequest req, Map<String, String> fields) {
		ApiError body = new ApiError(LocalDateTime.now(), status.value(), status.getReasonPhrase(),
				message, req.getRequestURI(), fields);
		return ResponseEntity.status(status).body(body);
	}
}
