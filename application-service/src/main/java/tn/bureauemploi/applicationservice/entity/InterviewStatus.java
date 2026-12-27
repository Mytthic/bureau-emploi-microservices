package tn.bureauemploi.applicationservice.entity;

/**
 * Lifecycle of an interview (MS3 document, section 3: planning, confirmation, rescheduling,
 * cancellation, completion).
 *
 *   SCHEDULED --confirm (candidate)--> CONFIRMED --complete (recruiter)--> COMPLETED
 *   SCHEDULED / CONFIRMED --request reschedule (candidate)--> RESCHEDULE_REQUESTED
 *   SCHEDULED / CONFIRMED / RESCHEDULE_REQUESTED --reschedule (recruiter)--> SCHEDULED (confirm again)
 *   SCHEDULED / CONFIRMED / RESCHEDULE_REQUESTED --cancel (candidate or recruiter)--> CANCELLED
 */
public enum InterviewStatus {
	SCHEDULED,
	CONFIRMED,
	RESCHEDULE_REQUESTED,
	CANCELLED,
	COMPLETED;

	/** Planned and not finished: it can still be rescheduled or cancelled. */
	public boolean isOpen() {
		return this == SCHEDULED || this == CONFIRMED || this == RESCHEDULE_REQUESTED;
	}
}
