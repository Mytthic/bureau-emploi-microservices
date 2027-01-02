package tn.bureauemploi.reputationservice.client;

import java.util.UUID;

import org.springframework.stereotype.Component;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import tn.bureauemploi.reputationservice.exception.NotFoundException;
import tn.bureauemploi.reputationservice.exception.ServiceUnavailableException;

/** Asks MS1 (candidate-service) if a candidate really exists. */
@Component
public class CandidateDirectory {

	private final CandidateClient client;

	public CandidateDirectory(CandidateClient client) {
		this.client = client;
	}

	/** 404 if nobody has this candidate profile, 503 if MS1 does not answer. */
	public void requireCandidate(UUID candidateId) {
		boolean exists;
		try {
			exists = client.names(candidateId).stream().anyMatch(c -> candidateId.equals(c.userId()));
		} catch (FeignException | CallNotPermittedException e) {
			throw new ServiceUnavailableException("The list of candidates is not available, try again later", e);
		}
		if (!exists) {
			throw new NotFoundException("This candidate does not exist");
		}
	}
}
