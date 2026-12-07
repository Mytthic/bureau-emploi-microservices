package tn.bureauemploi.reputationservice.enums;

/** What Nadia did during a mediation (one MediationAction = one intervention). */
public enum MediationActionType {
	CONTACT_CANDIDATE,      // hear the candidate's explanation
	CONTACT_RECRUITER,      // hear the company's explanation
	DOCUMENT_REVIEW,        // check the evidence (contract, schedules...)
	JOINT_MEETING,          // meeting with both parties
	PROPOSAL,               // propose a solution
	OTHER
}
