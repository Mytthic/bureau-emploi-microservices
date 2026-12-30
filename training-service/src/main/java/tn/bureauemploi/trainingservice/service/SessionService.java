package tn.bureauemploi.trainingservice.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.trainingservice.dto.SessionRequest;
import tn.bureauemploi.trainingservice.dto.SessionResponse;
import tn.bureauemploi.trainingservice.entity.Enrollment;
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
import tn.bureauemploi.trainingservice.messaging.OutboxService;
import tn.bureauemploi.trainingservice.repository.EnrollmentRepository;
import tn.bureauemploi.trainingservice.repository.TrainingSessionRepository;
import tn.bureauemploi.trainingservice.security.CurrentUser;

/** Sessions: planning, start, end, cancellation. */
@Service
@Transactional
public class SessionService {

	private static final List<SessionStatus> OPEN = List.of(SessionStatus.SCHEDULED, SessionStatus.IN_PROGRESS);
	private static final List<EnrollmentStatus> CURRENT = List.of(EnrollmentStatus.REGISTERED,
			EnrollmentStatus.IN_PROGRESS);

	private final TrainingSessionRepository sessions;
	private final EnrollmentRepository enrollments;
	private final TrainingService trainingService;
	private final TrainerService trainerService;
	private final OutboxService outbox;

	public SessionService(TrainingSessionRepository sessions, EnrollmentRepository enrollments,
			TrainingService trainingService, TrainerService trainerService, OutboxService outbox) {
		this.sessions = sessions;
		this.enrollments = enrollments;
		this.trainingService = trainingService;
		this.trainerService = trainerService;
		this.outbox = outbox;
	}

	// ---------------------------------------------------------------- reading

	@Transactional(readOnly = true)
	public List<SessionResponse> findByTraining(UUID trainingId, CurrentUser user) {
		trainingService.getVisible(trainingId, user);   // 404 if the training is not public
		return sessions.findByTrainingIdOrderByStartDateAsc(trainingId).stream()
				.map(s -> toResponse(s, manages(s, user))).toList();
	}

	@Transactional(readOnly = true)
	public SessionResponse findById(UUID id, CurrentUser user) {
		TrainingSession session = get(id);
		if (!manages(session, user)) {
			trainingService.getVisible(session.getTraining().getId(), user);
		}
		return toResponse(session, manages(session, user));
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
		Trainer trainer = training.getTrainer();
		if (request.trainerId() != null) {
			trainer = trainerService.get(request.trainerId());
			if (!trainer.isAvailable()) {
				throw new ConflictException("The chosen trainer is deactivated");
			}
		}
		TrainingSession session = new TrainingSession();
		session.setTraining(training);
		session.setTrainer(trainer);
		checkDates(request, trainer, null);
		copy(request, session);
		session = sessions.save(session);
		if (!trainer.getId().equals(training.getTrainer().getId())) {
			outbox.sessionAssigned(session);
		}
		return toResponse(session);
	}

	/**
	 * Not started yet: everything can change, but never fewer seats than the candidates already enrolled.
	 * Started: only the place and the link of the meeting.
	 */
	public SessionResponse update(UUID id, CurrentUser user, SessionRequest request) {
		TrainingSession session = lockOwned(id, user);
		if (!OPEN.contains(session.getStatus())) {
			throw new ConflictException("A finished or cancelled session can no longer be changed");
		}
		boolean sameDates = request.startDate().equals(session.getStartDate())
				&& request.endDate().equals(session.getEndDate());
		if (session.getStatus() == SessionStatus.IN_PROGRESS && !(sameDates
				&& request.capacity() == session.getCapacity() && request.mode() == session.getMode())) {
			throw new ConflictException("The session has started: only the place and the meeting link can change");
		}
		if (!sameDates) {
			checkDates(request, session.getTrainer(), id);
		}
		if (request.capacity() < seatsTaken(session)) {
			throw new ConflictException(seatsTaken(session)
					+ " candidates are already enrolled: there must be at least as many seats");
		}
		String before = practicalDetails(session);
		copy(request, session);
		if (!practicalDetails(session).equals(before)) {   // more seats: the candidates do not care
			outbox.sessionChanged(enrollments.findBySessionIdAndStatusIn(id, CURRENT));
		}
		return toResponse(session);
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
		if (session.getMode() == SessionMode.ONLINE && session.getMeetingLink() == null) {
			throw new ConflictException("Add the meeting link before starting an online session");
		}
		move(session, SessionStatus.SCHEDULED, SessionStatus.IN_PROGRESS);
		List<Enrollment> registered = enrollments.findBySessionIdAndStatus(id, EnrollmentStatus.REGISTERED);
		registered.forEach(e -> e.setStatus(EnrollmentStatus.IN_PROGRESS));
		outbox.sessionStarted(registered);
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
		List<Enrollment> registered = enrollments.findBySessionIdAndStatus(id, EnrollmentStatus.REGISTERED);
		registered.forEach(e -> e.setStatus(EnrollmentStatus.CANCELLED));
		outbox.sessionCancelled(registered);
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

	private static boolean manages(TrainingSession session, CurrentUser user) {
		return user.admin() || session.getTrainer().getKeycloakUserId().equals(user.id());
	}

	/** sessionId = the session being changed (null for a new one): it cannot overlap itself. */
	private void checkDates(SessionRequest request, Trainer trainer, UUID sessionId) {
		LocalDate today = LocalDate.now();
		if (request.startDate().isBefore(today)) {
			throw new BadRequestException("The start date cannot be in the past");
		}
		if (request.startDate().isAfter(today.plusYears(1))) {
			throw new BadRequestException("The session must start within one year");
		}
		if (request.endDate().isBefore(request.startDate())) {
			throw new BadRequestException("The end date must be the same day as the start date or later");
		}
		if (request.endDate().isAfter(request.startDate().plusYears(1))) {
			throw new BadRequestException("A session cannot last more than one year");
		}
		sessions.findByTrainerIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(trainer.getId(),
				OPEN, request.endDate(), request.startDate()).stream()
				.filter(other -> !other.getId().equals(sessionId)).findFirst().ifPresent(other -> {
					throw new ConflictException("The trainer already runs \"" + other.getTraining().getTitle() + "\" from "
							+ other.getStartDate() + " to " + other.getEndDate() + ": choose other dates");
				});
	}

	private static void copy(SessionRequest request, TrainingSession session) {
		String location = blankToNull(request.location());
		if (request.mode() != SessionMode.ONLINE && location == null) {
			throw new BadRequestException("A location is required for an on-site or hybrid session");
		}
		session.setStartDate(request.startDate());
		session.setEndDate(request.endDate());
		session.setCapacity(request.capacity());
		session.setMode(request.mode());
		session.setLocation(request.mode() == SessionMode.ONLINE ? null : location);
		session.setMeetingLink(request.mode() == SessionMode.ONSITE ? null : blankToNull(request.meetingLink()));
	}

	/** What a candidate needs to know to come. */
	private static String practicalDetails(TrainingSession s) {
		return s.getStartDate() + "|" + s.getEndDate() + "|" + s.getMode() + "|" + s.getLocation() + "|"
				+ s.getMeetingLink();
	}

	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.trim();
	}

	private TrainingSession lockOwned(UUID id, CurrentUser user) {
		TrainingSession session = lock(id);
		requireRunBy(session, user);
		return session;
	}

	private long seatsTaken(TrainingSession session) {
		return enrollments.countBySessionIdAndStatusNot(session.getId(), EnrollmentStatus.CANCELLED);
	}

	/** For the trainer who runs the session: with the meeting link. */
	private SessionResponse toResponse(TrainingSession session) {
		return toResponse(session, true);
	}

	private SessionResponse toResponse(TrainingSession session, boolean withLink) {
		return TrainingMapper.toResponse(session, seatsTaken(session), withLink);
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
