package tn.bureauemploi.trainingservice.messaging;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import tn.bureauemploi.trainingservice.entity.Certificate;
import tn.bureauemploi.trainingservice.entity.Enrollment;
import tn.bureauemploi.trainingservice.entity.OutboxEvent;
import tn.bureauemploi.trainingservice.entity.Trainer;
import tn.bureauemploi.trainingservice.entity.Training;
import tn.bureauemploi.trainingservice.entity.TrainingSession;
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

	// Each method = one event = one notification of user-service (MS0). The certificate also goes to MS1.

	/** The admin opened or closed the profile of a trainer. */
	public void trainerActive(Trainer trainer) {
		EventType type = trainer.isActive() ? EventType.TRAINER_ACTIVATED : EventType.TRAINER_DEACTIVATED;
		UUID eventId = UUID.randomUUID();
		LocalDateTime now = LocalDateTime.now();
		TrainingEvent event = new TrainingEvent(eventId, type.eventName(), now, null, null, null,
				trainer.getKeycloakUserId(), null, null, null, null, null, null, null, null, null);
		outbox.save(new OutboxEvent(eventId, trainer.getId(), type.eventName(), type.routingKey(), toJson(event), now));
	}

	/** The admin must read this training. */
	public void trainingSubmitted(Training training) {
		save(EventType.TRAINING_SUBMITTED, training);
	}

	public void trainingApproved(Training training) {
		save(EventType.TRAINING_APPROVED, training);
	}

	public void trainingRejected(Training training) {
		save(EventType.TRAINING_REJECTED, training);
	}

	/** By an admin, not by its trainer. */
	public void trainingArchived(Training training) {
		save(EventType.TRAINING_ARCHIVED, training);
	}

	/** The session will be run by another trainer than the one who wrote the training. */
	public void sessionAssigned(TrainingSession session) {
		save(EventType.SESSION_ASSIGNED, session.getId(), session.getTraining(), session, null, null);
	}

	/** One event for each candidate: new dates, new place or new link. */
	public void sessionChanged(List<Enrollment> enrollments) {
		enrollments.forEach(e -> save(EventType.SESSION_CHANGED, e, null));
	}

	public void sessionStarted(List<Enrollment> enrollments) {
		enrollments.forEach(e -> save(EventType.SESSION_STARTED, e, null));
	}

	public void sessionCancelled(List<Enrollment> enrollments) {
		enrollments.forEach(e -> save(EventType.SESSION_CANCELLED, e, null));
	}

	public void enrollmentCreated(Enrollment enrollment) {
		save(EventType.ENROLLMENT_CREATED, enrollment, null);
	}

	public void enrollmentCancelled(Enrollment enrollment) {
		save(EventType.ENROLLMENT_CANCELLED, enrollment, null);
	}

	public void trainingCompleted(Enrollment enrollment) {
		save(EventType.TRAINING_COMPLETED, enrollment, null);
	}

	public void certificateIssued(Certificate certificate) {
		save(EventType.CERTIFICATE_ISSUED, certificate.getEnrollment(), certificate);
	}

	private void save(EventType type, Training training) {
		save(type, training.getId(), training, null, null, null);
	}

	private void save(EventType type, Enrollment enrollment, Certificate certificate) {
		TrainingSession session = enrollment.getSession();
		save(type, certificate == null ? enrollment.getId() : certificate.getId(), session.getTraining(), session,
				enrollment, certificate);
	}

	/** session, enrollment and certificate can be null. */
	private void save(EventType type, UUID aggregateId, Training training, TrainingSession session,
			Enrollment enrollment, Certificate certificate) {
		UUID eventId = UUID.randomUUID();
		LocalDateTime now = LocalDateTime.now();
		Trainer trainer = session == null ? training.getTrainer() : session.getTrainer();

		TrainingEvent event = new TrainingEvent(eventId, type.eventName(), now,
				enrollment == null ? null : enrollment.getId(),
				enrollment == null ? null : enrollment.getCandidateId(),
				enrollment == null ? null : enrollment.getCandidateName(),
				trainer.getKeycloakUserId(),
				session == null ? null : session.getId(),
				training.getId(), training.getTitle(), training.getCategory(),
				enrollment == null ? null : enrollment.getFinalResult(),
				certificate == null ? null : certificate.getId(),
				certificate == null ? null : certificate.getCertificateNumber(),
				certificate == null ? null : certificate.getVerificationCode(),
				certificate == null ? null : certificate.getIssueDate());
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
