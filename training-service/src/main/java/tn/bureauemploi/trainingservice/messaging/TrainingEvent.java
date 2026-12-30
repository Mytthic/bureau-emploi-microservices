package tn.bureauemploi.trainingservice.messaging;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

import tn.bureauemploi.trainingservice.enums.FinalResult;

/**
 * JSON sent to RabbitMQ. The same shape for all the events; empty fields are left out:
 * an event about a training has no candidate, an event about a session has no candidate if it is for the trainer,
 * finalResult only in TrainingCompleted, the certificate fields only in CertificateIssued.
 * trainerId = the Keycloak id of the trainer to notify: who runs the session, or who wrote the training.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TrainingEvent(
		UUID eventId,
		String eventType,
		LocalDateTime occurredAt,
		UUID enrollmentId,
		UUID candidateId,
		String candidateName,
		UUID trainerId,
		UUID sessionId,
		UUID trainingId,
		String trainingTitle,
		String category,
		FinalResult finalResult,
		UUID certificateId,
		String certificateNumber,
		String verificationCode,
		LocalDate issueDate) {
}
