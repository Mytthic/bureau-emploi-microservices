package tn.bureauemploi.applicationservice.entity;

/**
 * Lifecycle of an application (MS3 document, section 10):
 *
 *   SUBMITTED -> UNDER_REVIEW -> SHORTLISTED -> INTERVIEWING -> ACCEPTED / REJECTED
 *
 * - The recruiter can REJECT at any step before a final decision.
 * - The candidate can WITHDRAW at any step before a final decision.
 * - ACCEPTED, REJECTED and WITHDRAWN are final: nothing can change after them.
 */
public enum ApplicationStatus {
	SUBMITTED,
	UNDER_REVIEW,
	SHORTLISTED,
	INTERVIEWING,
	ACCEPTED,
	REJECTED,
	WITHDRAWN;

	/** true for ACCEPTED, REJECTED and WITHDRAWN (final decisions). */
	public boolean isFinal() {
		return this == ACCEPTED || this == REJECTED || this == WITHDRAWN;
	}

	/** Is it allowed to go from this status to {@code next}? */
	public boolean canMoveTo(ApplicationStatus next) {
		if (isFinal()) {
			return false;
		}
		if (next == REJECTED || next == WITHDRAWN) {
			return true;   // possible from any non-final status
		}
		return switch (this) {
			case SUBMITTED -> next == UNDER_REVIEW;
			case UNDER_REVIEW -> next == SHORTLISTED;
			case SHORTLISTED -> next == INTERVIEWING;
			case INTERVIEWING -> next == ACCEPTED;
			default -> false;
		};
	}
}
