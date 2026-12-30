package tn.bureauemploi.applicationservice.messaging;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JSON sent to RabbitMQ when something happens to an interview (routing key "interview.*", see EVENTS.md).
 * user-service (MS0) turns it into a notification. cancelledBy = "CANDIDATE" or "RECRUITER", only if it is cancelled.
 */
public record InterviewEvent(
		UUID eventId,
		String eventType,
		LocalDateTime occurredAt,
		UUID interviewId,
		UUID applicationId,
		UUID candidateId,
		String recruiterId,
		String candidateName,
		String jobTitle,
		String companyName,
		LocalDateTime scheduledAt,
		String cancelledBy) {
}
