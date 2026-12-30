package tn.bureauemploi.trainingservice.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.trainingservice.client.CandidateDirectory;
import tn.bureauemploi.trainingservice.dto.EnrollmentResponse;
import tn.bureauemploi.trainingservice.entity.Enrollment;
import tn.bureauemploi.trainingservice.entity.TrainingSession;
import tn.bureauemploi.trainingservice.enums.EnrollmentStatus;
import tn.bureauemploi.trainingservice.enums.FinalResult;
import tn.bureauemploi.trainingservice.enums.SessionStatus;
import tn.bureauemploi.trainingservice.enums.TrainingStatus;
import tn.bureauemploi.trainingservice.exception.ConflictException;
import tn.bureauemploi.trainingservice.exception.NotFoundException;
import tn.bureauemploi.trainingservice.mapper.TrainingMapper;
import tn.bureauemploi.trainingservice.messaging.OutboxService;
import tn.bureauemploi.trainingservice.repository.CertificateRepository;
import tn.bureauemploi.trainingservice.repository.EnrollmentRepository;
import tn.bureauemploi.trainingservice.security.CurrentUser;

/** Enrollment, cancellation, progress and final result. */
@Service
@Transactional
public class EnrollmentService {

	private static final List<EnrollmentStatus> CURRENT = List.of(EnrollmentStatus.REGISTERED,
			EnrollmentStatus.IN_PROGRESS);

	private final EnrollmentRepository enrollments;
	private final CertificateRepository certificates;
	private final SessionService sessionService;
	private final CandidateDirectory candidates;
	private final OutboxService outbox;

	public EnrollmentService(EnrollmentRepository enrollments, CertificateRepository certificates,
			SessionService sessionService, CandidateDirectory candidates, OutboxService outbox) {
		this.enrollments = enrollments;
		this.certificates = certificates;
		this.sessionService = sessionService;
		this.candidates = candidates;
		this.outbox = outbox;
	}

	// ---------------------------------------------------------------- candidate

	/**
	 * Books a seat. The session row is LOCKED first, then we count the seats: if two candidates
	 * ask for the last seat at the same time, the second one waits, then gets "session full".
	 */
	public EnrollmentResponse enroll(UUID sessionId, CurrentUser user) {
		candidates.requireProfile(user);   // MS1, before the lock: never call the network while holding it

		TrainingSession session = sessionService.lock(sessionId);
		if (session.getTraining().getStatus() != TrainingStatus.PUBLISHED) {
			throw new NotFoundException("Session not found");   // not public yet
		}
		if (!session.getTrainer().isAvailable() || !session.getTraining().getTrainer().isAvailable()) {
			throw new ConflictException("The trainer is not available: enrollment is closed for this session");
		}
		if (session.getStatus() != SessionStatus.SCHEDULED || session.getStartDate().isBefore(LocalDate.now())) {
			throw new ConflictException("Enrollment is closed for this session");
		}
		Enrollment enrollment = enrollments.findByCandidateIdAndSessionId(user.id(), sessionId).orElse(null);
		if (enrollment != null && enrollment.getStatus() != EnrollmentStatus.CANCELLED) {
			throw new ConflictException("You are already enrolled in this session");
		}
		enrollments.findByCandidateIdAndStatusInAndSessionStartDateLessThanEqualAndSessionEndDateGreaterThanEqual(
				user.id(), CURRENT, session.getEndDate(), session.getStartDate()).stream().findFirst().ifPresent(other -> {
					TrainingSession busy = other.getSession();
					throw new ConflictException("You already follow \"" + busy.getTraining().getTitle() + "\" from "
							+ busy.getStartDate() + " to " + busy.getEndDate() + ", on the same dates");
				});
		if (enrollments.countBySessionIdAndStatusNot(sessionId, EnrollmentStatus.CANCELLED) >= session.getCapacity()) {
			throw new ConflictException("This session is full");
		}

		if (enrollment == null) {
			enrollment = new Enrollment();
			enrollment.setSession(session);
			enrollment.setCandidateId(user.id());
		}
		// A candidate who cancelled and comes back uses the same row: UNIQUE(candidate_id, session_id)
		enrollment.setCandidateName(user.fullName());
		enrollment.setEnrollmentDate(LocalDateTime.now());
		enrollment.setStatus(EnrollmentStatus.REGISTERED);
		enrollment = enrollments.save(enrollment);
		outbox.enrollmentCreated(enrollment);
		return TrainingMapper.toResponse(enrollment, null);
	}

	/** The candidate frees the seat, only before the session starts. */
	public EnrollmentResponse cancel(UUID id, CurrentUser user) {
		Enrollment enrollment = get(id);
		if (!enrollment.getCandidateId().equals(user.id())) {
			throw new NotFoundException("Enrollment not found");
		}
		sessionService.lock(enrollment.getSession().getId());   // not at the same time as "start"
		if (enrollment.getStatus() != EnrollmentStatus.REGISTERED
				|| enrollment.getSession().getStatus() != SessionStatus.SCHEDULED) {
			throw new ConflictException("You can only cancel before the session starts");
		}
		enrollment.setStatus(EnrollmentStatus.CANCELLED);
		outbox.enrollmentCancelled(enrollment);
		return TrainingMapper.toResponse(enrollment, null);
	}

	@Transactional(readOnly = true)
	public List<EnrollmentResponse> findMine(UUID candidateId) {
		return toResponses(enrollments.findByCandidateIdOrderByEnrollmentDateDesc(candidateId));
	}

	// ---------------------------------------------------------------- trainer

	@Transactional(readOnly = true)
	public List<EnrollmentResponse> findBySession(UUID sessionId, CurrentUser user) {
		TrainingSession session = sessionService.get(sessionId);
		if (!user.admin()) {
			sessionService.requireRunBy(session, user);
		}
		return toResponses(enrollments.findBySessionIdOrderByEnrollmentDateAsc(sessionId));
	}

	public EnrollmentResponse updateProgress(UUID id, CurrentUser user, int progressPercentage) {
		Enrollment enrollment = getInProgress(id, user);
		enrollment.setProgressPercentage(progressPercentage);
		return TrainingMapper.toResponse(enrollment, null);
	}

	/**
	 * Final decision: it can be recorded only once. PASSED = the whole training was followed: 100% progress,
	 * and not before the last day. FAILED is possible at any time (e.g. the candidate no longer comes).
	 */
	public EnrollmentResponse recordResult(UUID id, CurrentUser user, FinalResult result) {
		Enrollment enrollment = getInProgress(id, user);
		if (result == FinalResult.PASSED) {
			LocalDate lastDay = enrollment.getSession().getEndDate();
			if (LocalDate.now().isBefore(lastDay)) {
				throw new ConflictException("A candidate can pass from the last day of the session (" + lastDay + ")");
			}
			if (enrollment.getProgressPercentage() < 100) {
				throw new ConflictException("The progress must be 100% before the result \"Passed\"");
			}
		}
		enrollment.setFinalResult(result);
		enrollment.setStatus(EnrollmentStatus.COMPLETED);
		outbox.trainingCompleted(enrollment);
		return TrainingMapper.toResponse(enrollment, null);
	}

	// ------------------------------------------------ used by CertificateService

	Enrollment get(UUID id) {
		return enrollments.findById(id).orElseThrow(() -> new NotFoundException("Enrollment not found"));
	}

	private Enrollment getInProgress(UUID id, CurrentUser user) {
		Enrollment enrollment = get(id);
		sessionService.requireRunBy(enrollment.getSession(), user);
		if (enrollment.getStatus() != EnrollmentStatus.IN_PROGRESS) {
			throw new ConflictException("The enrollment is " + enrollment.getStatus() + ", not IN_PROGRESS");
		}
		return enrollment;
	}

	/** Adds the certificate ids with ONE extra query for the whole list. */
	private List<EnrollmentResponse> toResponses(List<Enrollment> list) {
		Map<UUID, UUID> certificateIds = certificates
				.findByEnrollmentIdIn(list.stream().map(Enrollment::getId).toList()).stream()
				.collect(Collectors.toMap(c -> c.getEnrollment().getId(), c -> c.getId()));
		return list.stream().map(e -> TrainingMapper.toResponse(e, certificateIds.get(e.getId()))).toList();
	}
}
