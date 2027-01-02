package tn.bureauemploi.trainingservice.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import tn.bureauemploi.trainingservice.exception.ConflictException;
import tn.bureauemploi.trainingservice.exception.ServiceUnavailableException;
import tn.bureauemploi.trainingservice.security.CurrentUser;

/** Asks MS1 for the profile of the connected candidate. */
@Component
@ConditionalOnProperty(name = "training.candidate-check.mode", havingValue = "remote")
public class RemoteCandidateDirectory implements CandidateDirectory {

	private final CandidateClient client;

	public RemoteCandidateDirectory(CandidateClient client) {
		this.client = client;
	}

	@Override
	public void requireProfile(CurrentUser candidate) {
		try {
			client.myProfile();
		} catch (FeignException.NotFound e) {
			throw new ConflictException("Create your candidate dossier first (menu Candidates, My dossier), then enroll");
		} catch (FeignException | CallNotPermittedException e) {
			throw new ServiceUnavailableException("Your dossier cannot be checked right now. Try again in a moment.", e);
		}
	}
}
