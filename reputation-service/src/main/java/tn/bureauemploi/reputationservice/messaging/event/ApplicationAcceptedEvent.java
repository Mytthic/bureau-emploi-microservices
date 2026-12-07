package tn.bureauemploi.reputationservice.messaging.event;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published by MS3 (application-service) when a recruiter ACCEPTS an application.
 * Routing key "application.accepted". Example JSON:
 * { "applicationId": "...", "candidateId": "...", "recruiterId": "...",
 *   "jobOfferId": "...", "acceptedAt": "2026-12-07T18:00:00" }
 * Unknown extra fields are ignored, so MS3 can add fields without breaking us.
 */
public record ApplicationAcceptedEvent(
		UUID applicationId,
		UUID candidateId,
		UUID recruiterId,
		UUID jobOfferId,
		LocalDateTime acceptedAt) {
}
