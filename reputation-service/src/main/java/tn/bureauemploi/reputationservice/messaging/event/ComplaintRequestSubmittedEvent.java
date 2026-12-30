package tn.bureauemploi.reputationservice.messaging.event;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published by MS5 when a candidate asks for help. Routing key "complaint-request.submitted".
 * user-service (MS0) listens to it and notifies the agents.
 *
 * Confidential: it does not say who asked, nor why.
 */
public record ComplaintRequestSubmittedEvent(
		UUID eventId,
		String eventType,
		int version,
		UUID requestId,
		LocalDateTime submittedAt) {

	public static ComplaintRequestSubmittedEvent of(UUID requestId) {
		return new ComplaintRequestSubmittedEvent(UUID.randomUUID(), "ComplaintRequestSubmitted", 1, requestId,
				LocalDateTime.now());
	}
}
