package tn.bureauemploi.jobservice.messaging;

import java.time.Instant;
import java.util.UUID;

public record JobOfferEvent(
	String eventType,
	String eventVersion,
	UUID jobOfferId,
	UUID recruiterId,
	Instant occurredAt
) {
}
