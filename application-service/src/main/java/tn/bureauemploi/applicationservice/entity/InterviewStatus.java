package tn.bureauemploi.applicationservice.entity;

/**
 * Lifecycle of an interview (MS3 document, section 3: planning, confirmation,
 * rescheduling, cancellation, completion).
 * A rescheduled interview goes back to SCHEDULED: the candidate must confirm again.
 */
public enum InterviewStatus {
	SCHEDULED,
	CONFIRMED,
	CANCELLED,
	COMPLETED
}
