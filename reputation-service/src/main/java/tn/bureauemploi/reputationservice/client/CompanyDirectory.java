package tn.bureauemploi.reputationservice.client;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import tn.bureauemploi.reputationservice.exception.NotFoundException;
import tn.bureauemploi.reputationservice.exception.ServiceUnavailableException;

/** Asks MS2 (job-service) if a company really exists. */
@Component
public class CompanyDirectory {

	private final CompanyClient client;

	public CompanyDirectory(CompanyClient client) {
		this.client = client;
	}

	/** The name of the company of this recruiter. Empty if it is unknown or if MS2 does not answer:
	 *  a recommendation is not refused for that. */
	public Optional<String> nameOf(UUID recruiterId) {
		try {
			return client.companies().stream().filter(c -> recruiterId.equals(c.recruiterId()))
					.map(CompanyClient.Company::companyName).findFirst();
		} catch (FeignException | CallNotPermittedException e) {
			return Optional.empty();
		}
	}

	/** 404 if the company is unknown or not verified, 503 if MS2 does not answer. */
	public void requireCompany(UUID recruiterId) {
		boolean exists;
		try {
			exists = client.companies().stream().anyMatch(c -> recruiterId.equals(c.recruiterId()));
		} catch (FeignException | CallNotPermittedException e) {
			throw new ServiceUnavailableException("The list of companies is not available, try again later", e);
		}
		if (!exists) {
			throw new NotFoundException("This company does not exist or is not verified yet");
		}
	}
}
