package tn.bureauemploi.jobservice.messaging;

import java.time.Instant;
import java.util.UUID;

/**
 * A decision about a company or one of its offers, for the notifications of user-service (MS0).
 * recruiterId = the Keycloak id of the recruiter. jobOfferId and jobTitle are null if it is about the company.
 */
public record RecruiterEvent(
	UUID eventId,
	String eventType,
	String eventVersion,
	UUID recruiterId,
	String companyName,
	UUID jobOfferId,
	String jobTitle,
	Instant occurredAt
) {
}
