package tn.bureauemploi.reputationservice.enums;

/**
 * Nadia's decision when she moderates a review (and later a recommendation).
 * APPROVE -> the review becomes PUBLISHED (a recommendation becomes APPROVED)
 * REJECT  -> REJECTED, with a note explaining why
 */
public enum ModerationDecision {
	APPROVE, REJECT
}
