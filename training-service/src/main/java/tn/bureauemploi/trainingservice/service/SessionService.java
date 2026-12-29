package tn.bureauemploi.trainingservice.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.trainingservice.dto.SessionRequest;
import tn.bureauemploi.trainingservice.dto.SessionResponse;
import tn.bureauemploi.trainingservice.entity.Trainer;
import tn.bureauemploi.trainingservice.entity.Training;
import tn.bureauemploi.trainingservice.entity.TrainingSession;
import tn.bureauemploi.trainingservice.enums.EnrollmentStatus;
import tn.bureauemploi.trainingservice.enums.SessionMode;
import tn.bureauemploi.trainingservice.enums.SessionStatus;
import tn.bureauemploi.trainingservice.enums.TrainingStatus;
import tn.bureauemploi.trainingservice.exception.BadRequestException;
import tn.bureauemploi.trainingservice.exception.ConflictException;
import tn.bureauemploi.trainingservice.exception.ForbiddenException;
import tn.bureauemploi.trainingservice.exception.NotFoundException;
import tn.bureauemploi.trainingservice.mapper.TrainingMapper;
import tn.bureauemploi.trainingservice.repository.EnrollmentRepository;
import tn.bureauemploi.trainingservice.repository.TrainingSessionRepository;
import tn.bureauemploi.trainingservice.security.CurrentUser;

/** Sessions: planning, start, end, cancellation. */
@Service
@Transactional
public class SessionService {

	private final TrainingSessionRepository sessions;
	private final EnrollmentRepository enrollments;
	private final TrainingService trainingService;
	private final TrainerService trainerService;

	public SessionService(TrainingSessionRepository sessions, EnrollmentRepository enrollments,
			TrainingService trainingService, TrainerService trainerService) {
		this.sessions = sessions;
		this.enrollments = enrollments;
		this.trainingService = trainingService;
		this.trainerService = trainerService;
	}

	// ---------------------------------------------------------------- reading

	@Transactional(readOnly = true)
	public List<SessionResponse> findByTraining(UUID trainingId, CurrentUser user) {
		trainingService.getVisible(trainingId, user);   // 404 if the training is not public
		return sessions.findByTrainingIdOrderByStartDateAsc(trainingId).stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public SessionResponse findById(UUID id, CurrentUser user) {
		TrainingSession session = get(id);
		if (!user.admin() && !session.getTrainer().getKeycloakUserId().equals(user.id())) {
			trainingService.getVisible(session.getTraining().getId(), user);
		}
		return toResponse(session);
	}

	@Transactional(readOnly = true)
	public List<SessionResponse> findMine(UUID keycloakUserId) {
		return sessions.findByTrainerKeycloakUserIdOrderByStartDateDesc(keycloakUserId).stream()
				.map(this::toResponse).toList();
	}

	// ---------------------------------------------------------------- trainer

	public SessionResponse create(UUID trainingId, CurrentUser user, SessionRequest request) {
		Training training = trainingService.getOwned(trainingId, user);
		if (training.getStatus() != TrainingStatus.APPROVED && training.getStatus() != TrainingStatus.PUBLISHED) {
			throw new ConflictException("The training must be approved before planning a session");
		}
		if (request.endDate().isBefore(request.startDate())) {
			throw new BadRequestException("The end date must be the same day as the start date or later");
		}
		if (request.mode() != SessionMode.ONLINE && (request.location() == null || request.location().isBlank())) {
			throw new BadRequestException("A location is required for an on-site or hybrid session");
		}
		Trainer trainer = training.getTrainer();
		if (request.trainerId() != null) {
			trainer = trainerService.get(request.trainerId());
			if (!trainer.isActive()) {
				throw new ConflictException("The chosen trainer is deactivated");
			}
		}
		TrainingSession session = new TrainingSession();
		session.setTraining(training);
		session.setTrainer(trainer);
		session.setStartDate(request.startDate());
		session.setEndDate(request.endDate());
		session.setCapacity(request.capacity());
		session.setLocation(request.location());
		session.setMode(request.mode());
		return toResponse(sessions.save(session));
	}

	/**
	 * Starts the session, not before its start date: enrollment closes and every REGISTERED
	 * candidate becomes IN_PROGRESS.
	 */
	public SessionResponse start(UUID id, CurrentUser user) {
		TrainingSession session = lockOwned(id, user);
		if (LocalDate.now().isBefore(session.getStartDate())) {
			throw new ConflictException("This session cannot start before " + session.getStartDate());
		}
		move(session, SessionStatus.SCHEDULED, SessionStatus.IN_PROGRESS);
		enrollments.findBySessionIdAndStatus(id, EnrollmentStatus.REGISTERED)
				.forEach(e -> e.setStatus(EnrollmentStatus.IN_PROGRESS));
		return toResponse(session);
	}

	/** Ends the session, only when every candidate has a final result. */
	public SessionResponse complete(UUID id, CurrentUser user) {
		TrainingSession session = lockOwned(id, user);
		if (enrollments.existsBySessionIdAndStatus(id, EnrollmentStatus.IN_PROGRESS)) {
			throw new ConflictException("Record the final result of every candidate before closing the session");
		}
		move(session, SessionStatus.IN_PROGRESS, SessionStatus.COMPLETED);
		return toResponse(session);
	}

	/** Cancels a session that has not started, and all its enrollments. */
	public SessionResponse cancel(UUID id, CurrentUser user) {
		TrainingSession session = lockOwned(id, user);
		move(session, SessionStatus.SCHEDULED, SessionStatus.CANCELLED);
		enrollments.findBySessionIdAndStatus(id, EnrollmentStatus.REGISTERED)
				.forEach(e -> e.setStatus(EnrollmentStatus.CANCELLED));
		return toResponse(session);
	}

	// ------------------------------------------------ used by EnrollmentService

	TrainingSession get(UUID id) {
		return sessions.findById(id).orElseThrow(SessionService::notFound);
	}

	/** Reads the session and locks its row until the end of the transaction. */
	TrainingSession lock(UUID id) {
		return sessions.lockById(id).orElseThrow(SessionService::notFound);
	}

	/** Only the trainer who runs the session manages it. */
	void requireRunBy(TrainingSession session, CurrentUser user) {
		Trainer trainer = trainerService.requireActive(user.id());
		if (!session.getTrainer().getId().equals(trainer.getId())) {
			throw new ForbiddenException("This session is run by another trainer");
		}
	}

	private TrainingSession lockOwned(UUID id, CurrentUser user) {
		TrainingSession session = lock(id);
		requireRunBy(session, user);
		return session;
	}

	private SessionResponse toResponse(TrainingSession session) {
		return TrainingMapper.toResponse(session,
				enrollments.countBySessionIdAndStatusNot(session.getId(), EnrollmentStatus.CANCELLED));
	}

	private static void move(TrainingSession session, SessionStatus from, SessionStatus to) {
		if (session.getStatus() != from) {
			throw new ConflictException("The session is " + session.getStatus() + ": only a " + from
					+ " session can become " + to);
		}
		session.setStatus(to);
	}

	private static NotFoundException notFound() {
		return new NotFoundException("Session not found");
	}
}
