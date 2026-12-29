package tn.bureauemploi.applicationservice.exception;

/** -> HTTP 503: another microservice that we need does not answer. */
public class ServiceUnavailableException extends RuntimeException {
	public ServiceUnavailableException(String message, Throwable cause) {
		super(message, cause);
	}
}
