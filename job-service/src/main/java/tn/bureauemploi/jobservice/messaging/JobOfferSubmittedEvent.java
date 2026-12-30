package tn.bureauemploi.jobservice.messaging;

import java.time.Instant;
import java.util.UUID;

/** A recruiter asks the admin to check an offer. user-service (MS0) turns it into a notification for the admin. */
public record JobOfferSubmittedEvent(
	UUID eventId,
	String eventType,
	String eventVersion,
	UUID jobOfferId,
	String jobTitle,
	String companyName,
	Instant occurredAt
) {
}
