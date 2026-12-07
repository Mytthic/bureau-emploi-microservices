package tn.bureauemploi.reputationservice.messaging.event;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.reputationservice.enums.ComplaintType;

/**
 * Event published by MS5 when Nadia opens an official complaint.
 * Routing key "complaint.opened".
 *
 * Versioned (eventType + version) as asked by the architecture document.
 * Confidential: it carries only ids and the type, never the subject or description.
 */
public record ComplaintOpenedEvent(
		UUID eventId,
		String eventType,
		int version,
		UUID complaintId,
		UUID complaintRequestId,
		UUID requesterKeycloakId,
		UUID targetRecruiterId,
		ComplaintType type,
		UUID agentId,
		LocalDateTime openedAt) {

	public static final String TYPE = "ComplaintOpened";
	public static final int VERSION = 1;
}
