package tn.bureauemploi.trainingservice.messaging;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

import tn.bureauemploi.trainingservice.enums.FinalResult;

/**
 * JSON sent to RabbitMQ. The same shape for the 4 events; empty fields are left out:
 * TrainingSubmitted has only the training,
 * finalResult only in TrainingCompleted, the certificate fields only in CertificateIssued.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TrainingEvent(
		UUID eventId,
		String eventType,
		LocalDateTime occurredAt,
		UUID enrollmentId,
		UUID candidateId,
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
