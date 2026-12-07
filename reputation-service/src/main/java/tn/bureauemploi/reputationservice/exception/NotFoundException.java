package tn.bureauemploi.reputationservice.exception;

/** Thrown when something doesn't exist. Turned into HTTP 404 by GlobalExceptionHandler. */
public class NotFoundException extends RuntimeException {
	public NotFoundException(String message) {
		super(message);
	}
}
