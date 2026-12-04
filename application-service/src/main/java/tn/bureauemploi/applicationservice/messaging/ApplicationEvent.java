package tn.bureauemploi.applicationservice.messaging;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.applicationservice.entity.ApplicationStatus;

/**
 * JSON sent to RabbitMQ each time an application changes status (see application-service/EVENTS.md).
 * oldStatus is null for ApplicationSubmitted.
 */
public record ApplicationEvent(
		UUID eventId,
		String eventType,
		LocalDateTime occurredAt,
		UUID applicationId,
		UUID candidateId,
		UUID jobOfferId,
		ApplicationStatus oldStatus,
		ApplicationStatus newStatus,
		String changedBy,
		String comment) {
}
