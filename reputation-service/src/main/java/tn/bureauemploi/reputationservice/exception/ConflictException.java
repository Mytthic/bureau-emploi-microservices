package tn.bureauemploi.reputationservice.exception;

/**
 * Thrown when the action conflicts with the current state
 * (e.g. profile already exists, forbidden status change). Turned into HTTP 409.
 */
public class ConflictException extends RuntimeException {
	public ConflictException(String message) {
		super(message);
	}
}
