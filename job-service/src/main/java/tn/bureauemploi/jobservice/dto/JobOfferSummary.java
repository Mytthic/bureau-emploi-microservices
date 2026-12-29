package tn.bureauemploi.jobservice.dto;

import java.util.UUID;

/**
 * What the other services need to know about an offer: its title, its owner, and whether it is open.
 * recruiterId = the Keycloak id of the recruiter, the id that the other services store.
 */
public record JobOfferSummary(
	UUID id,
	String title,
	String companyName,
	UUID recruiterId,
	boolean open
) {
}
