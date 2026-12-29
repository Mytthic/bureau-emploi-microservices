package tn.bureauemploi.applicationservice.config;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Fixed data used while MS1 / MS2 do not exist yet (prefix "ms3.stub" in the configuration).
 *
 * closedJobOffers : job offers that are NOT open (candidates get 409 when applying).
 * jobOfferOwners  : jobOfferId -> Keycloak id of the recruiter who owns it.
 *                   An offer that is not in this map is accepted for ANY recruiter.
 */
@ConfigurationProperties(prefix = "ms3.stub")
public record StubProperties(List<UUID> closedJobOffers, Map<UUID, String> jobOfferOwners) {

	public StubProperties {
		closedJobOffers = closedJobOffers == null ? List.of() : closedJobOffers;
		jobOfferOwners = jobOfferOwners == null ? Map.of() : jobOfferOwners;
	}
}
