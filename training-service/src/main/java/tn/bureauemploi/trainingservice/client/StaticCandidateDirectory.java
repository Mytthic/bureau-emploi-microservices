package tn.bureauemploi.trainingservice.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import tn.bureauemploi.trainingservice.security.CurrentUser;

/** To work on this service alone, without MS1: the role CANDIDAT in the token is enough. */
@Component
@ConditionalOnProperty(name = "training.candidate-check.mode", havingValue = "static", matchIfMissing = true)
public class StaticCandidateDirectory implements CandidateDirectory {

	@Override
	public void requireProfile(CurrentUser candidate) {
		// nothing to check
	}
}
