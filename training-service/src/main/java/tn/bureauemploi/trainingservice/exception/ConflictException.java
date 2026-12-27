package tn.bureauemploi.trainingservice.exception;

/** 409: the request is correct, but a business rule forbids it now (session full, wrong status...). */
public class ConflictException extends RuntimeException {
	public ConflictException(String message) {
		super(message);
	}
}
