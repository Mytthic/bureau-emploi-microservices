package tn.bureauemploi.trainingservice.client;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import tn.bureauemploi.trainingservice.exception.ServiceUnavailableException;

/** Asks MS2 to compare the open offers with the dossier of the connected candidate. */
@Component
@ConditionalOnProperty(name = "training.candidate-check.mode", havingValue = "remote")
public class RemoteMissingSkills implements MissingSkills {

	private final JobClient client;

	public RemoteMissingSkills(JobClient client) {
		this.client = client;
	}

	@Override
	public List<List<String>> ofTheCandidate() {
		try {
			return client.matches().stream().map(JobClient.JobMatch::missing).toList();
		} catch (FeignException | CallNotPermittedException e) {
			throw new ServiceUnavailableException("The job offers cannot be read right now. Try again in a moment.", e);
		}
	}
}
