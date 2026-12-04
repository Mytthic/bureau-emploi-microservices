package tn.bureauemploi.applicationservice.entity;

/**
 * Lifecycle of an application (MS3 document, section 10):
 * SUBMITTED -> UNDER_REVIEW -> SHORTLISTED -> INTERVIEWING -> ACCEPTED / REJECTED.
 * WITHDRAWN = the candidate withdrew before a final decision.
 */
public enum ApplicationStatus {
	SUBMITTED,
	UNDER_REVIEW,
	SHORTLISTED,
	INTERVIEWING,
	ACCEPTED,
	REJECTED,
	WITHDRAWN
}
