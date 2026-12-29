package tn.bureauemploi.reputationservice.exception;

/** Another microservice that we need does not answer. Turned into HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {
	public ServiceUnavailableException(String message, Throwable cause) {
		super(message, cause);
	}
}
