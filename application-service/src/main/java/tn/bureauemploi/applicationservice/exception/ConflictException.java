package tn.bureauemploi.applicationservice.exception;

/** -> HTTP 409 Conflict: duplicate application, forbidden status change... */
public class ConflictException extends RuntimeException {
	public ConflictException(String message) {
		super(message);
	}
}
