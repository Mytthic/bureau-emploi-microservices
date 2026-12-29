package tn.bureauemploi.applicationservice.client;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import feign.FeignException;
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

	/** Empty if MS2 does not know this offer; 503 if MS2 does not answer. */
	private Optional<JobOfferSummary> find(UUID jobOfferId) {
		try {
			return jobService.summaries(List.of(jobOfferId)).stream().findFirst();
		} catch (FeignException e) {
			throw new ServiceUnavailableException("The job offers are not available, try again later.", e);
		}
	}
}
