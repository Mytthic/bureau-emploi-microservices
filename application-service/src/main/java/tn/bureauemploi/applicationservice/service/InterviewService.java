package tn.bureauemploi.applicationservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.applicationservice.dto.EvaluationRequest;
import tn.bureauemploi.applicationservice.dto.EvaluationResponse;
import tn.bureauemploi.applicationservice.dto.InterviewResponse;
import tn.bureauemploi.applicationservice.dto.RescheduleInterviewRequest;
import tn.bureauemploi.applicationservice.dto.RescheduleRequest;
import tn.bureauemploi.applicationservice.dto.ScheduleInterviewRequest;
import tn.bureauemploi.applicationservice.entity.Application;
import tn.bureauemploi.applicationservice.entity.ApplicationStatus;
import tn.bureauemploi.applicationservice.entity.Interview;
import tn.bureauemploi.applicationservice.entity.InterviewEvaluation;
import tn.bureauemploi.applicationservice.entity.InterviewMode;
import tn.bureauemploi.applicationservice.entity.InterviewStatus;
import tn.bureauemploi.applicationservice.exception.ConflictException;
import tn.bureauemploi.applicationservice.exception.ForbiddenOperationException;
import tn.bureauemploi.applicationservice.exception.InvalidRequestException;
import tn.bureauemploi.applicationservice.exception.ResourceNotFoundException;
import tn.bureauemploi.applicationservice.mapper.InterviewMapper;
import tn.bureauemploi.applicationservice.messaging.OutboxService;
import tn.bureauemploi.applicationservice.repository.InterviewEvaluationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewRepository;

/**
 * Interviews and evaluations (MS3 document, sections 3 and 7, steps 6-7).
 *
 * Interview lifecycle:
 *   SCHEDULED --confirm (candidate)--> CONFIRMED --complete (recruiter)--> COMPLETED --> evaluation
 *   SCHEDULED / CONFIRMED --reschedule (recruiter)--> SCHEDULED (the candidate confirms again)
 *   SCHEDULED / CONFIRMED --cancel (recruiter)--> CANCELLED
 */
@Service
public class InterviewService {

	private static final int MAX_MONTHS_AHEAD = 6;

	private final InterviewRepository interviewRepository;
	private final InterviewEvaluationRepository evaluationRepository;
	private final ApplicationService applicationService;
	/** Tells the other person (notification of user-service). */
	private final OutboxService outbox;
	/** Where automatic meeting rooms are created (Jitsi Meet: free, real, no account needed). */
	private final String meetingBaseUrl;

	public InterviewService(InterviewRepository interviewRepository,
			InterviewEvaluationRepository evaluationRepository, ApplicationService applicationService, OutboxService outbox,
			@Value("${ms3.meeting.base-url:https://meet.jit.si}") String meetingBaseUrl) {
		this.meetingBaseUrl = meetingBaseUrl.endsWith("/") ? meetingBaseUrl : meetingBaseUrl + "/";
		this.interviewRepository = interviewRepository;
		this.evaluationRepository = evaluationRepository;
		this.applicationService = applicationService;
		this.outbox = outbox;
	}

	/**
	 * The recruiter of the offer plans an interview. The application must be SHORTLISTED
	 * (it then moves automatically to INTERVIEWING) or already INTERVIEWING (second interview).
	 */
	@Transactional
	public InterviewResponse schedule(UUID applicationId, String recruiterId, ScheduleInterviewRequest request) {
		Application application = applicationService.getOrThrow(applicationId);
		applicationService.requireRecruiterAccess(application, recruiterId);

		String location = locationFor(request.mode(), request.location(), null);   // checked before any change
		ApplicationStatus status = application.getStatus();
		if (status != ApplicationStatus.SHORTLISTED && status != ApplicationStatus.INTERVIEWING) {
			throw new ConflictException("An interview can only be planned for a SHORTLISTED or INTERVIEWING application (current: "
					+ status + ")");
		}
		requireFree(recruiterId, application, request.scheduledAt(), request.durationMinutes(), null);
		if (status == ApplicationStatus.SHORTLISTED) {
			applicationService.changeStatus(application, ApplicationStatus.INTERVIEWING, recruiterId, "Interview scheduled");
		}

		Interview interview = new Interview();
		interview.setApplication(application);
		interview.setScheduledAt(request.scheduledAt());
		interview.setDurationMinutes(request.durationMinutes());
		interview.setMode(request.mode());
		interview.setMeetingLink(meetingLinkFor(request.mode(), request.meetingLink(), null));
		interview.setLocation(location);
		interview.setStatus(InterviewStatus.SCHEDULED);
		interview.setRecruiterKeycloakId(recruiterId);
		interview = interviewRepository.save(interview);
		outbox.recordInterview(interview, "scheduled");
		return toResponse(interview);
	}

	/** Interviews of an application: for its candidate, the recruiter of the offer, or ADMIN. */
	@Transactional(readOnly = true)
	public List<InterviewResponse> listForApplication(UUID applicationId, String userId, boolean isAdmin,
			boolean isRecruiter) {
		Application application = applicationService.getOrThrow(applicationId);
		if (!isAdmin && !isCandidateOf(application, userId)) {
			if (!isRecruiter) {
				throw new ForbiddenOperationException("You are not allowed to see this application.");
			}
			applicationService.requireRecruiterAccess(application, userId);
		}
		return interviewRepository.findByApplicationIdOrderByScheduledAtAsc(applicationId).stream()
				.map(this::toResponse)
				.toList();
	}

	/** GET /api/interviews/me: all the interviews of the candidate, or of the recruiter who planned them. */
	@Transactional(readOnly = true)
	public List<InterviewResponse> findMine(String userId, boolean isRecruiter) {
		List<Interview> interviews = isRecruiter
				? interviewRepository.findByRecruiterKeycloakIdAndApplicationWarnedFalseOrderByScheduledAtAsc(userId)
				: interviewRepository.findByApplicationCandidateIdOrderByScheduledAtAsc(UUID.fromString(userId));
		return interviews.stream().map(this::toResponse).toList();
	}

	/** GET /api/interviews/{id}: one interview (candidate of the application, recruiter of the offer, ADMIN). */
	@Transactional(readOnly = true)
	public InterviewResponse findById(UUID interviewId, String userId, boolean isAdmin, boolean isRecruiter) {
		Interview interview = getOrThrow(interviewId);
		applicationService.requireCanView(interview.getApplication(), userId, isAdmin, isRecruiter);
		return toResponse(interview);
	}

	/** The candidate confirms a SCHEDULED interview. */
	@Transactional
	public InterviewResponse confirm(UUID interviewId, String candidateId) {
		Interview interview = getOrThrow(interviewId);
		if (!isCandidateOf(interview.getApplication(), candidateId)) {
			throw new ForbiddenOperationException("Only the candidate of this application can confirm the interview.");
		}
		requireStatus(interview, InterviewStatus.SCHEDULED);
		interview.setStatus(InterviewStatus.CONFIRMED);
		outbox.recordInterview(interview, "confirmed");
		return toResponse(interview);
	}

	/**
	 * The recruiter moves the interview to another date (also the answer to a reschedule request):
	 * the candidate must confirm again.
	 */
	@Transactional
	public InterviewResponse reschedule(UUID interviewId, String recruiterId, RescheduleInterviewRequest request) {
		Interview interview = getForRecruiter(interviewId, recruiterId);
		requireStatus(interview, InterviewStatus.SCHEDULED, InterviewStatus.CONFIRMED,
				InterviewStatus.RESCHEDULE_REQUESTED);
		InterviewMode newMode = request.mode() != null ? request.mode() : interview.getMode();
		String location = locationFor(newMode, request.location(), interview.getLocation());
		requireFree(recruiterId, interview.getApplication(), request.scheduledAt(),
				request.durationMinutes() != null ? request.durationMinutes() : interview.getDurationMinutes(), interviewId);
		interview.setScheduledAt(request.scheduledAt());
		if (request.durationMinutes() != null) {
			interview.setDurationMinutes(request.durationMinutes());
		}
		if (request.mode() != null) {
			interview.setMode(request.mode());
		}
		interview.setMeetingLink(meetingLinkFor(interview.getMode(), request.meetingLink(), interview.getMeetingLink()));
		interview.setLocation(location);
		interview.clearRescheduleRequest();
		interview.setStatus(InterviewStatus.SCHEDULED);
		outbox.recordInterview(interview, "rescheduled");
		return toResponse(interview);
	}

	/**
	 * POST /api/interviews/{id}/reschedule-request: the candidate asks for another date
	 * (optional reason and proposed date). The recruiter then reschedules it, or cancels it.
	 */
	@Transactional
	public InterviewResponse requestReschedule(UUID interviewId, String candidateId, RescheduleRequest request) {
		Interview interview = getOrThrow(interviewId);
		if (!isCandidateOf(interview.getApplication(), candidateId)) {
			throw new ForbiddenOperationException("Only the candidate of this application can ask for another date.");
		}
		requireStatus(interview, InterviewStatus.SCHEDULED, InterviewStatus.CONFIRMED);
		String reason = request == null || request.reason() == null || request.reason().isBlank()
				? null : request.reason().trim();
		LocalDateTime proposedAt = request == null ? null : request.proposedAt();
		requireNear(proposedAt);
		interview.requestReschedule(reason, proposedAt);
		outbox.recordInterview(interview, "reschedule-requested");
		return toResponse(interview);
	}

	/** The candidate of the application, or the recruiter of the offer, cancels a planned interview. */
	@Transactional
	public InterviewResponse cancel(UUID interviewId, String userId, boolean isRecruiter) {
		Interview interview = getOrThrow(interviewId);
		String by;
		if (isCandidateOf(interview.getApplication(), userId)) {
			by = "CANDIDATE";
		} else if (isRecruiter) {
			applicationService.requireRecruiterAccess(interview.getApplication(), userId);
			by = "RECRUITER";
		} else {
			throw new ForbiddenOperationException("You are not allowed to cancel this interview.");
		}
		requireStatus(interview, InterviewStatus.SCHEDULED, InterviewStatus.CONFIRMED,
				InterviewStatus.RESCHEDULE_REQUESTED);
		interview.cancel(by);
		outbox.recordInterview(interview, "cancelled");
		return toResponse(interview);
	}

	/** The recruiter marks a CONFIRMED interview as done. */
	@Transactional
	public InterviewResponse complete(UUID interviewId, String recruiterId) {
		Interview interview = getForRecruiter(interviewId, recruiterId);
		requireStatus(interview, InterviewStatus.CONFIRMED);
		if (interview.getScheduledAt().isAfter(LocalDateTime.now())) {
			throw new ConflictException("This interview has not started yet.");
		}
		interview.setStatus(InterviewStatus.COMPLETED);
		return toResponse(interview);
	}

	/** The recruiter evaluates a COMPLETED interview. At most one evaluation per interview. */
	@Transactional
	public EvaluationResponse evaluate(UUID interviewId, String recruiterId, EvaluationRequest request) {
		Interview interview = getForRecruiter(interviewId, recruiterId);
		requireStatus(interview, InterviewStatus.COMPLETED);
		if (evaluationRepository.existsByInterviewId(interviewId)) {
			throw new ConflictException("This interview has already been evaluated.");
		}
		InterviewEvaluation evaluation = new InterviewEvaluation();
		evaluation.setInterview(interview);
		evaluation.setScore(request.score());
		evaluation.setFeedback(request.feedback());
		evaluation.setRecommendation(request.recommendation());
		evaluation.setEvaluatorKeycloakId(recruiterId);
		// saveAndFlush: the UNIQUE(interview_id) constraint protects against two evaluations at the same time
		return InterviewMapper.toResponse(evaluationRepository.saveAndFlush(evaluation));
	}

	/**
	 * PUT /api/interviews/{id}/evaluation: the recruiter corrects the evaluation,
	 * as long as no final decision was taken on the application.
	 */
	@Transactional
	public EvaluationResponse updateEvaluation(UUID interviewId, String recruiterId, EvaluationRequest request) {
		Interview interview = getForRecruiter(interviewId, recruiterId);
		InterviewEvaluation evaluation = evaluationRepository.findByInterviewId(interviewId)
				.orElseThrow(() -> new ResourceNotFoundException("This interview has no evaluation yet"));
		ApplicationStatus status = interview.getApplication().getStatus();
		if (status.isFinal()) {
			throw new ConflictException("The evaluation can no longer be modified: the application is " + status);
		}
		evaluation.setScore(request.score());
		evaluation.setFeedback(request.feedback());
		evaluation.setRecommendation(request.recommendation());
		evaluation.setEvaluatorKeycloakId(recruiterId);
		evaluation.setEvaluatedAt(LocalDateTime.now());
		return InterviewMapper.toResponse(evaluation);
	}

	/** The evaluation of an interview: for the recruiter of the offer or ADMIN. */
	@Transactional(readOnly = true)
	public EvaluationResponse getEvaluation(UUID interviewId, String userId, boolean isAdmin) {
		Interview interview = getOrThrow(interviewId);
		if (!isAdmin) {
			applicationService.requireRecruiterAccess(interview.getApplication(), userId);
		}
		return evaluationRepository.findByInterviewId(interviewId)
				.map(InterviewMapper::toResponse)
				.orElseThrow(() -> new ResourceNotFoundException("This interview has no evaluation yet"));
	}

	// ------------------------------------------------------------------ helpers

	private Interview getOrThrow(UUID interviewId) {
		return interviewRepository.findById(interviewId)
				.orElseThrow(() -> new ResourceNotFoundException("Interview " + interviewId + " not found"));
	}

	/** Loads the interview and checks that the caller is the recruiter of the job offer. */
	private Interview getForRecruiter(UUID interviewId, String recruiterId) {
		Interview interview = getOrThrow(interviewId);
		applicationService.requireRecruiterAccess(interview.getApplication(), recruiterId);
		return interview;
	}

	private InterviewResponse toResponse(Interview interview) {
		return InterviewMapper.toResponse(interview, interview.getStatus() == InterviewStatus.COMPLETED
				&& evaluationRepository.existsByInterviewId(interview.getId()));
	}

	/** The date is near enough, and neither the recruiter nor the candidate has another interview at that time. */
	private void requireFree(String recruiterId, Application application, LocalDateTime start, int minutes,
			UUID movedInterviewId) {
		requireNear(start);
		LocalDateTime end = start.plusMinutes(minutes);
		Predicate<Interview> overlaps = i -> i.getStatus().isOpen() && !i.getId().equals(movedInterviewId)
				&& i.getScheduledAt().isBefore(end)
				&& i.getScheduledAt().plusMinutes(i.getDurationMinutes()).isAfter(start);
		if (interviewRepository.findByRecruiterKeycloakIdOrderByScheduledAtAsc(recruiterId).stream().anyMatch(overlaps)) {
			throw new ConflictException("You already have an interview at that time.");
		}
		if (interviewRepository.findByApplicationCandidateIdOrderByScheduledAtAsc(application.getCandidateId()).stream()
				.anyMatch(overlaps)) {
			throw new ConflictException("The candidate already has an interview at that time.");
		}
	}

	private static void requireNear(LocalDateTime date) {
		if (date != null && date.isAfter(LocalDateTime.now().plusMonths(MAX_MONTHS_AHEAD))) {
			throw new InvalidRequestException("Choose a date in the next " + MAX_MONTHS_AHEAD + " months.");
		}
	}

	/**
	 * Location of an interview: required for ON_SITE (the recruiter chooses the place, usually the workplace
	 * of the job offer), none for VIDEO or PHONE.
	 */
	private static String locationFor(InterviewMode mode, String requestedLocation, String currentLocation) {
		if (mode != InterviewMode.ON_SITE) {
			return null;
		}
		String location = requestedLocation != null && !requestedLocation.isBlank()
				? requestedLocation.trim() : currentLocation;
		if (location == null || location.isBlank()) {
			throw new InvalidRequestException("The location is required for an on-site interview.");
		}
		return location;
	}

	/**
	 * Meeting link of an interview:
	 * - not a VIDEO interview: no link;
	 * - the recruiter gave a link (e.g. Google Meet): keep it;
	 * - otherwise keep the current one, or create a new Jitsi Meet room
	 *   (https://meet.jit.si/BureauEmploi-xxxx: a real meeting, nothing to install, no account).
	 */
	private String meetingLinkFor(InterviewMode mode, String requestedLink, String currentLink) {
		if (mode != InterviewMode.VIDEO) {
			return null;
		}
		if (requestedLink != null && !requestedLink.isBlank()) {
			return requestedLink.trim();
		}
		if (currentLink != null && !currentLink.isBlank()) {
			return currentLink;
		}
		return meetingBaseUrl + "BureauEmploi-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
	}

	private static boolean isCandidateOf(Application application, String userId) {
		return application.getCandidateId().toString().equals(userId);
	}

	private static void requireStatus(Interview interview, InterviewStatus... allowed) {
		for (InterviewStatus s : allowed) {
			if (interview.getStatus() == s) {
				return;
			}
		}
		throw new ConflictException("Not allowed when the interview is " + interview.getStatus());
	}
}
