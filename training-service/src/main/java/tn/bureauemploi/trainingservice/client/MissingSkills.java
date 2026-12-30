package tn.bureauemploi.trainingservice.client;

import java.util.List;

/**
 * "Which skills do the open offers ask, that this candidate does not have?" (MS2, which asks MS1).
 * Two versions, chosen by training.candidate-check.mode: static or remote.
 */
public interface MissingSkills {

	/** One list for each open offer. */
	List<List<String>> ofTheCandidate();
}
