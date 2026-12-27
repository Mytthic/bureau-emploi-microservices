package tn.bureauemploi.trainingservice.exception;

/** 400: the values sent do not make sense together (e.g. endDate before startDate). */
public class BadRequestException extends RuntimeException {
	public BadRequestException(String message) {
		super(message);
	}
}
