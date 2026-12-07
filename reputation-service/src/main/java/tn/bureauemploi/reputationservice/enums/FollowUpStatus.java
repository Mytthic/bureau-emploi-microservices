package tn.bureauemploi.reputationservice.enums;

/**
 * Life cycle of an EmploymentFollowUp.
 *
 *   PENDING_CONFIRMATION ──► ACTIVE ──► CLOSED
 *
 * PENDING_CONFIRMATION : the application was ACCEPTED in MS3, but ACCEPTED does not
 *                        prove the person really started the job.
 * ACTIVE               : Nadia confirmed the real hire (hireConfirmedAt is set).
 * CLOSED               : the follow-up is finished.
 */
public enum FollowUpStatus {
	PENDING_CONFIRMATION, ACTIVE, CLOSED;

	public boolean canMoveTo(FollowUpStatus next) {
		return switch (this) {
			case PENDING_CONFIRMATION -> next == ACTIVE;
			case ACTIVE               -> next == CLOSED;
			case CLOSED               -> false;   // final status
		};
	}
}
