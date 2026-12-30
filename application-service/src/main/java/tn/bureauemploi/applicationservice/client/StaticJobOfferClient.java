package tn.bureauemploi.applicationservice.client;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import tn.bureauemploi.applicationservice.client.JobServiceApi.JobOfferSummary;
import tn.bureauemploi.applicationservice.config.StubProperties;

/**
 * Replaces MS2 (job-service) in the tests, or to run MS3 alone.
 * Active when ms3.job-service.mode = static (the default when config-repo is not used).
 *
 * - every offer is open, except those listed in ms3.stub.closed-job-offers
 * - an offer listed in ms3.stub.job-offer-owners belongs to that recruiter only;
 *   any other offer is accepted for every recruiter (a warning is logged).
 */
@Component
@EnableConfigurationProperties(StubProperties.class)
@ConditionalOnProperty(name = "ms3.job-service.mode", havingValue = "static", matchIfMissing = true)
public class StaticJobOfferClient implements JobOfferClient {

	private static final Logger log = LoggerFactory.getLogger(StaticJobOfferClient.class);

	private final StubProperties stub;

	public StaticJobOfferClient(StubProperties stub) {
		this.stub = stub;
		log.warn("MS2 (job-service) is SIMULATED: job offers are checked with static data (ms3.stub.*)");
	}

	@Override
	public boolean isOpenForApplications(UUID jobOfferId) {
		return !stub.closedJobOffers().contains(jobOfferId);
	}

	@Override
	public boolean isOwnedBy(UUID jobOfferId, String recruiterKeycloakId) {
		String owner = stub.jobOfferOwners().get(jobOfferId);
		if (owner == null) {
			log.warn("Job offer {} has no static owner: recruiter {} is accepted", jobOfferId, recruiterKeycloakId);
			return true;
		}
		return owner.equals(recruiterKeycloakId);
	}

	@Override
	public Set<UUID> ownedAmong(Set<UUID> jobOfferIds, String recruiterKeycloakId) {
		return jobOfferIds.stream().filter(id -> isOwnedBy(id, recruiterKeycloakId)).collect(Collectors.toSet());
	}

	@Override
	public Optional<JobOfferSummary> describe(UUID jobOfferId) {
		return Optional.ofNullable(stub.jobOfferOwners().get(jobOfferId))
				.map(owner -> new JobOfferSummary(jobOfferId, "Job offer", "Company", UUID.fromString(owner), true));
	}
}
