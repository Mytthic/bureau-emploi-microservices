package tn.bureauemploi.applicationservice.exception;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.servlet.http.HttpServletRequest;
import tn.bureauemploi.applicationservice.dto.ApiError;

/**
 * Turns exceptions into clean JSON errors with the right HTTP status.
 * (401 and 403 for missing token / wrong role are handled by Spring Security itself.)
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiError> notFound(ResourceNotFoundException ex, HttpServletRequest req) {
		return build(HttpStatus.NOT_FOUND, ex.getMessage(), req, null);
	}

	@ExceptionHandler(ForbiddenOperationException.class)
	public ResponseEntity<ApiError> forbidden(ForbiddenOperationException ex, HttpServletRequest req) {
		return build(HttpStatus.FORBIDDEN, ex.getMessage(), req, null);
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ApiError> conflict(ConflictException ex, HttpServletRequest req) {
		return build(HttpStatus.CONFLICT, ex.getMessage(), req, null);
	}

	@ExceptionHandler(InvalidRequestException.class)
	public ResponseEntity<ApiError> invalid(InvalidRequestException ex, HttpServletRequest req) {
		return build(HttpStatus.BAD_REQUEST, ex.getMessage(), req, null);
	}

	@ExceptionHandler(ServiceUnavailableException.class)
	public ResponseEntity<ApiError> unavailable(ServiceUnavailableException ex, HttpServletRequest req) {
		return build(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), req, null);
	}

	/** Two identical requests at the same moment: the UNIQUE constraint of the database stops the second one. */
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiError> dataIntegrity(DataIntegrityViolationException ex, HttpServletRequest req) {
		return build(HttpStatus.CONFLICT, "The data conflicts with an existing record (duplicate?).", req, null);
	}

	/** @Valid failed on a request body: list each wrong field. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> validation(MethodArgumentNotValidException ex, HttpServletRequest req) {
		Map<String, String> fields = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(err -> fields.putIfAbsent(err.getField(), err.getDefaultMessage()));
		return build(HttpStatus.BAD_REQUEST, "Validation failed", req, fields);
	}

	/** Malformed JSON, or a value that is not a valid UUID / enum in the body. */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
		return build(HttpStatus.BAD_REQUEST, "Malformed JSON request or invalid value", req, null);
	}

	/** e.g. /api/applications/abc/history : "abc" is not a UUID. */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiError> typeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
		return build(HttpStatus.BAD_REQUEST, "Invalid value for parameter '" + ex.getName() + "'", req, null);
	}

	/** A multipart request without the "cv" file. */
	@ExceptionHandler(MissingServletRequestPartException.class)
	public ResponseEntity<ApiError> missingPart(MissingServletRequestPartException ex, HttpServletRequest req) {
		return build(HttpStatus.BAD_REQUEST, "The file '" + ex.getRequestPartName() + "' is required", req, null);
	}

	/** A form field is missing, e.g. jobOfferId. */
	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ApiError> missingParam(MissingServletRequestParameterException ex, HttpServletRequest req) {
		return build(HttpStatus.BAD_REQUEST, "The field '" + ex.getParameterName() + "' is required", req, null);
	}

	/** The upload is bigger than spring.servlet.multipart.max-file-size. */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiError> tooLarge(MaxUploadSizeExceededException ex, HttpServletRequest req) {
		return build(HttpStatus.BAD_REQUEST, "The CV is too large: 5 MB maximum.", req, null);
	}

	private ResponseEntity<ApiError> build(HttpStatus status, String message, HttpServletRequest req,
			Map<String, String> fieldErrors) {
		ApiError body = new ApiError(LocalDateTime.now(), status.value(), status.getReasonPhrase(),
				message, req.getRequestURI(), fieldErrors);
		return ResponseEntity.status(status).body(body);
	}
}
