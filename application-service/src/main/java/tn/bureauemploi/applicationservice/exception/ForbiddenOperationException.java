package tn.bureauemploi.applicationservice.exception;

/** -> HTTP 403 Forbidden: the user has the right role, but this resource is not theirs. */
public class ForbiddenOperationException extends RuntimeException {
	public ForbiddenOperationException(String message) {
		super(message);
	}
}
