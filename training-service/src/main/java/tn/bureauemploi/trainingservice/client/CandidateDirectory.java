package tn.bureauemploi.trainingservice.client;

import tn.bureauemploi.trainingservice.security.CurrentUser;

/**
 * "Does this candidate have a profile in MS1?" (MS4 document, step 4).
 * Two versions, chosen by training.candidate-check.mode: static or remote.
 */
public interface CandidateDirectory {

	/** Throws ConflictException if the candidate has no profile. */
	void requireProfile(CurrentUser candidate);
}
