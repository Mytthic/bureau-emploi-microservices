package tn.bureauemploi.reputationservice.enums;

import java.util.Set;

/**
 * Life cycle of a CandidateRecommendation (same idea as reviews).
 *
 *   PENDING ──► APPROVED ──► DISPUTED ──► APPROVED (kept)
 *      │                        │
 *      └──────► REJECTED ◄──────┘
 *
 * DISPUTED : the candidate contested a recommendation about himself.
 */
public enum RecommendationStatus {
	PENDING, APPROVED, REJECTED, DISPUTED;

	public boolean canMoveTo(RecommendationStatus next) {
		return switch (this) {
			case PENDING  -> Set.of(APPROVED, REJECTED).contains(next);
			case APPROVED -> next == DISPUTED;
			case DISPUTED -> Set.of(APPROVED, REJECTED).contains(next);
			case REJECTED -> false;   // final status
		};
	}
}
