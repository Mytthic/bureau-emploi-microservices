package tn.bureauemploi.reputationservice.exception;

/** The request is missing something a business rule needs (e.g. a reason). Turned into HTTP 400. */
public class BadRequestException extends RuntimeException {
	public BadRequestException(String message) {
		super(message);
	}
}
