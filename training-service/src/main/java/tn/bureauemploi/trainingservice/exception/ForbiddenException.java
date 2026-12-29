package tn.bureauemploi.trainingservice.exception;

/** 403: right role, but this training / session / certificate belongs to someone else. */
public class ForbiddenException extends RuntimeException {
	public ForbiddenException(String message) {
		super(message);
	}
}
