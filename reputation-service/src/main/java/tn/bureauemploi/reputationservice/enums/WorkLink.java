package tn.bureauemploi.reputationservice.enums;

/**
 * What the follow-ups after hiring say about the author of a review and this company.
 * It helps the agent to decide: a person can also have worked there without this website (NONE).
 */
public enum WorkLink {
	/** An agent confirmed that this person started working there. */
	HIRE_CONFIRMED,
	/** The company accepted their application, nobody confirmed the start yet. */
	HIRE_NOT_CONFIRMED,
	/** Accepted, but the person never started. */
	DID_NOT_START,
	/** This website knows nothing about it. */
	NONE
}
