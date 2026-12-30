package tn.bureauemploi.trainingservice.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.trainingservice.entity.Enrollment;
import tn.bureauemploi.trainingservice.entity.TrainingSession;
import tn.bureauemploi.trainingservice.enums.EnrollmentStatus;
import tn.bureauemploi.trainingservice.enums.SessionStatus;
import tn.bureauemploi.trainingservice.enums.TrainingStatus;
import tn.bureauemploi.trainingservice.messaging.OutboxService;
import tn.bureauemploi.trainingservice.repository.EnrollmentRepository;
import tn.bureauemploi.trainingservice.repository.TrainerRepository;
import tn.bureauemploi.trainingservice.repository.TrainingRepository;
import tn.bureauemploi.trainingservice.repository.TrainingSessionRepository;

/**
 * What a change of an account (user-service, MS0) changes here. The same person is looked for among the
 * trainers and among the candidates; nothing happens if we do not know them.
 */
@Service
@Transactional
public class AccountService {

	private static final List<EnrollmentStatus> CURRENT = List.of(EnrollmentStatus.REGISTERED,
			EnrollmentStatus.IN_PROGRESS);

	private final TrainerRepository trainers;
	private final TrainingRepository trainings;
	private final TrainingSessionRepository sessions;
	private final EnrollmentRepository enrollments;
	private final OutboxService outbox;

	public AccountService(TrainerRepository trainers, TrainingRepository trainings,
			TrainingSessionRepository sessions, EnrollmentRepository enrollments, OutboxService outbox) {
		this.trainers = trainers;
		this.trainings = trainings;
		this.sessions = sessions;
		this.enrollments = enrollments;
		this.outbox = outbox;
	}

	/** trainerAccount = the account is enabled and still has the role FORMATEUR. */
	public void update(UUID userId, String firstName, String lastName, boolean trainerAccount) {
		trainers.findByKeycloakUserId(userId).ifPresent(trainer -> {
			trainer.setFirstName(firstName);
			trainer.setLastName(lastName);
			trainer.setAccountActive(trainerAccount);
		});
		String fullName = firstName + " " + lastName;
		enrollments.findByCandidateId(userId).forEach(e -> e.setCandidateName(fullName));
	}

	/**
	 * Candidate: the seats are free again. Trainer: the sessions are cancelled and the trainings archived.
	 * The certificates stay: they are proofs that a recruiter can still check.
	 */
	public void delete(UUID userId) {
		enrollments.findByCandidateIdAndStatusIn(userId, CURRENT)
				.forEach(e -> e.setStatus(EnrollmentStatus.CANCELLED));

		for (TrainingSession session : sessions.findOpenOf(userId,
				List.of(SessionStatus.SCHEDULED, SessionStatus.IN_PROGRESS))) {
			session.setStatus(SessionStatus.CANCELLED);
			List<Enrollment> registered = enrollments.findBySessionIdAndStatusIn(session.getId(), CURRENT);
			registered.forEach(e -> e.setStatus(EnrollmentStatus.CANCELLED));
			outbox.sessionCancelled(registered);
		}
		trainings.findByTrainerKeycloakUserIdOrderByCreatedAtDesc(userId)
				.forEach(t -> t.setStatus(TrainingStatus.ARCHIVED));
		trainers.findByKeycloakUserId(userId).ifPresent(trainer -> trainer.setAccountActive(false));
	}
}
