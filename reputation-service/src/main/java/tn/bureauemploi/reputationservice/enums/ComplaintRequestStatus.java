package tn.bureauemploi.reputationservice.enums;

import java.util.Set;

/**
 * Life cycle of a ComplaintRequest (the candidate's request to Nadia).
 *
 *   SUBMITTED ──► UNDER_REVIEW ──► APPROVED  (Nadia creates the official Complaint)
 *                       └────────► REJECTED  (refusal with a rejectionReason)
 *
 * A ComplaintRequest is NOT a Complaint: only Nadia can open the official Complaint.
 */
public enum ComplaintRequestStatus {
	SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED;

	public boolean canMoveTo(ComplaintRequestStatus next) {
		return switch (this) {
			case SUBMITTED    -> next == UNDER_REVIEW;
			case UNDER_REVIEW -> Set.of(APPROVED, REJECTED).contains(next);
			case APPROVED, REJECTED -> false;   // final statuses
		};
	}
}
