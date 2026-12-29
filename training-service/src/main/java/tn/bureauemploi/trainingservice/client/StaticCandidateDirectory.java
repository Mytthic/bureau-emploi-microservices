package tn.bureauemploi.trainingservice.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import tn.bureauemploi.trainingservice.security.CurrentUser;

/** Used while MS1 is not merged: the role CANDIDAT in the token is enough. */
@Component
@ConditionalOnProperty(name = "training.candidate-check.mode", havingValue = "static", matchIfMissing = true)
public class StaticCandidateDirectory implements CandidateDirectory {

	@Override
	public void requireProfile(CurrentUser candidate) {
		// nothing to check
	}
}
