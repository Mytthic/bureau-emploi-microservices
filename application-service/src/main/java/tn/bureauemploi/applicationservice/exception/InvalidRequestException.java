package tn.bureauemploi.applicationservice.exception;

/** -> HTTP 400 Bad Request: the request is well-formed but asks for something not allowed. */
public class InvalidRequestException extends RuntimeException {
	public InvalidRequestException(String message) {
		super(message);
	}
}
