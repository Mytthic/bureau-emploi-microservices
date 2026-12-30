package tn.bureauemploi.trainingservice.messaging;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import tn.bureauemploi.trainingservice.entity.Certificate;
import tn.bureauemploi.trainingservice.entity.Enrollment;
import tn.bureauemploi.trainingservice.entity.OutboxEvent;
import tn.bureauemploi.trainingservice.entity.Training;
import tn.bureauemploi.trainingservice.repository.OutboxEventRepository;

/**
 * Writes an event in the outbox table. MANDATORY = it must run inside the transaction of the
 * business change, so both are saved together, or neither.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class OutboxService {

	private final OutboxEventRepository outbox;
	private final ObjectMapper objectMapper;

	public OutboxService(OutboxEventRepository outbox, ObjectMapper objectMapper) {
		this.outbox = outbox;
		this.objectMapper = objectMapper;
	}

	/** The admin must read this training: user-service (MS0) sends a notification. */
	public void trainingSubmitted(Training training) {
		UUID eventId = UUID.randomUUID();
		LocalDateTime now = LocalDateTime.now();
		EventType type = EventType.TRAINING_SUBMITTED;
		TrainingEvent event = new TrainingEvent(eventId, type.eventName(), now, null, null, null, training.getId(),
				training.getTitle(), training.getCategory(), null, null, null, null, null);
		outbox.save(new OutboxEvent(eventId, training.getId(), type.eventName(), type.routingKey(), toJson(event), now));
	}

	public void enrollmentCreated(Enrollment enrollment) {
		save(EventType.ENROLLMENT_CREATED, enrollment, null);
	}

	public void trainingCompleted(Enrollment enrollment) {
		save(EventType.TRAINING_COMPLETED, enrollment, null);
	}

	public void certificateIssued(Certificate certificate) {
		save(EventType.CERTIFICATE_ISSUED, certificate.getEnrollment(), certificate);
	}

	private void save(EventType type, Enrollment enrollment, Certificate certificate) {
		UUID eventId = UUID.randomUUID();
		LocalDateTime now = LocalDateTime.now();
		Training training = enrollment.getSession().getTraining();

		TrainingEvent event = new TrainingEvent(eventId, type.eventName(), now, enrollment.getId(),
				enrollment.getCandidateId(), enrollment.getSession().getId(), training.getId(), training.getTitle(),
				training.getCategory(), enrollment.getFinalResult(),
				certificate == null ? null : certificate.getId(),
				certificate == null ? null : certificate.getCertificateNumber(),
				certificate == null ? null : certificate.getVerificationCode(),
				certificate == null ? null : certificate.getIssueDate());

		UUID aggregateId = certificate == null ? enrollment.getId() : certificate.getId();
		outbox.save(new OutboxEvent(eventId, aggregateId, type.eventName(), type.routingKey(), toJson(event), now));
	}

	private String toJson(TrainingEvent event) {
		try {
			return objectMapper.writeValueAsString(event);
		} catch (JsonProcessingException e) {
			throw new IllegalStateException("Cannot write event " + event.eventType() + " as JSON", e);
		}
	}
}
