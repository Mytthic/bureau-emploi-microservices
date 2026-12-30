package tn.bureauemploi.reputationservice.enums;

import java.util.Set;

/**
 * Life cycle of a CompanyReview.
 *
 *   PENDING ──► PUBLISHED ──► DISPUTED ──► PUBLISHED (kept)
 *      │                         │
 *      └──────► REJECTED ◄───────┘ (false, illegal or abusive)
 *
 * PENDING   : just posted by the candidate, nobody else sees it yet.
 * PUBLISHED : verified by Nadia, visible to everyone.
 * REJECTED  : refused by Nadia (with a moderationNote).
 * DISPUTED  : the recruiter contested it; still visible while Nadia re-checks it.
 */
public enum ReviewStatus {
	PENDING, PUBLISHED, REJECTED, DISPUTED;

	/** Returns true if the review is allowed to go from this status to "next". */
	public boolean canMoveTo(ReviewStatus next) {
		return switch (this) {
			case PENDING   -> Set.of(PUBLISHED, REJECTED).contains(next);
			case PUBLISHED -> next == DISPUTED;
			case DISPUTED  -> Set.of(PUBLISHED, REJECTED).contains(next);
			case REJECTED  -> next == PENDING;   // the author corrected it
		};
	}
}
