package tn.bureauemploi.reputationservice.messaging.event;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published by MS3 (application-service) when a recruiter ACCEPTS an application.
 * Routing key "application.accepted". Example JSON (the fields we use):
 * { "applicationId": "...", "candidateId": "...", "jobOfferId": "...",
 *   "changedBy": "...", "occurredAt": "2026-12-04T12:30:00" }
 * candidateId and changedBy are Keycloak user ids.
 * Unknown extra fields are ignored, so MS3 can add fields without breaking us.
 */
public record ApplicationAcceptedEvent(
		UUID applicationId,
		UUID candidateId,
		UUID recruiterId,   // optional: MS3 does not send it today
		UUID changedBy,     // who accepted: always the recruiter who owns the job offer
		UUID jobOfferId,
		LocalDateTime occurredAt) {

	/**
	 * The company that hires (one recruiter = one company).
	 * MS3 has no recruiterId field, but only the recruiter of the offer can accept an application,
	 * so changedBy is that recruiter.
	 */
	public UUID hiringRecruiterId() {
		return recruiterId != null ? recruiterId : changedBy;
	}
}
