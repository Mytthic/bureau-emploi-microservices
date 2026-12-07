package tn.bureauemploi.reputationservice.enums;

import java.util.Set;

/**
 * Life cycle of an official Complaint.
 *
 *   OPEN ──► IN_MEDIATION ──► RESOLVED   (resolution documented)
 *                  └────────► ESCALATED  (sent to a competent authority)
 *
 * IN_MEDIATION starts with Nadia's first MediationAction.
 * RESOLVED and ESCALATED are final: closedAt is set.
 */
public enum ComplaintStatus {
	OPEN, IN_MEDIATION, RESOLVED, ESCALATED;

	public boolean canMoveTo(ComplaintStatus next) {
		return switch (this) {
			case OPEN         -> next == IN_MEDIATION;
			case IN_MEDIATION -> Set.of(RESOLVED, ESCALATED).contains(next);
			case RESOLVED, ESCALATED -> false;   // final statuses
		};
	}

	/** A closed complaint can't receive new actions. */
	public boolean isClosed() {
		return this == RESOLVED || this == ESCALATED;
	}
}
