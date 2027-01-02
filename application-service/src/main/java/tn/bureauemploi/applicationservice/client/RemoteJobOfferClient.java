package tn.bureauemploi.applicationservice.client;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import tn.bureauemploi.applicationservice.client.JobServiceApi.JobOfferSummary;
import tn.bureauemploi.applicationservice.exception.ServiceUnavailableException;

/** Asks the real MS2 (job-service). Active when ms3.job-service.mode = remote (config-repo). */
@Component
@ConditionalOnProperty(name = "ms3.job-service.mode", havingValue = "remote")
public class RemoteJobOfferClient implements JobOfferClient {

	private final JobServiceApi jobService;

	public RemoteJobOfferClient(JobServiceApi jobService) {
		this.jobService = jobService;
	}

	@Override
	public boolean isOpenForApplications(UUID jobOfferId) {
		return find(jobOfferId).map(JobOfferSummary::open).orElse(false);
	}

	@Override
	public boolean isOwnedBy(UUID jobOfferId, String recruiterKeycloakId) {
		return find(jobOfferId).map(offer -> offer.recruiterId().toString().equals(recruiterKeycloakId)).orElse(false);
	}

	@Override
	public Set<UUID> ownedAmong(Set<UUID> jobOfferIds, String recruiterKeycloakId) {
		if (jobOfferIds.isEmpty()) {
			return Set.of();
		}
		return summaries(List.copyOf(jobOfferIds)).stream()
				.filter(offer -> offer.recruiterId().toString().equals(recruiterKeycloakId))
				.map(JobOfferSummary::id)
				.collect(Collectors.toSet());
	}

	@Override
	public Optional<JobOfferSummary> describe(UUID jobOfferId) {
		try {
			return find(jobOfferId);
		} catch (ServiceUnavailableException e) {
			return Optional.empty();
		}
	}

	/** Empty if MS2 does not know this offer; 503 if MS2 does not answer. */
	private Optional<JobOfferSummary> find(UUID jobOfferId) {
		return summaries(List.of(jobOfferId)).stream().findFirst();
	}

	private List<JobOfferSummary> summaries(List<UUID> jobOfferIds) {
		try {
			return jobService.summaries(jobOfferIds);
		} catch (FeignException | CallNotPermittedException e) {
			throw new ServiceUnavailableException("The job offers are not available, try again later.", e);
		}
	}
}
