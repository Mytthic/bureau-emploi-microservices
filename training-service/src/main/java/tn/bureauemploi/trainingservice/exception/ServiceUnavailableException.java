package tn.bureauemploi.trainingservice.exception;

/** 503: another microservice that we need did not answer. */
public class ServiceUnavailableException extends RuntimeException {
	public ServiceUnavailableException(String message, Throwable cause) {
		super(message, cause);
	}
}
