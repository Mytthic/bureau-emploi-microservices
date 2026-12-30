package tn.bureauemploi.applicationservice.service;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import tn.bureauemploi.applicationservice.client.JobOfferClient;
import tn.bureauemploi.applicationservice.dto.ApplicationHistoryResponse;
import tn.bureauemploi.applicationservice.dto.ApplicationResponse;
import tn.bureauemploi.applicationservice.dto.CreateApplicationRequest;
import tn.bureauemploi.applicationservice.dto.UpdateApplicationRequest;
import tn.bureauemploi.applicationservice.entity.Application;
import tn.bureauemploi.applicationservice.entity.ApplicationCv;
import tn.bureauemploi.applicationservice.entity.ApplicationHistory;
import tn.bureauemploi.applicationservice.entity.ApplicationStatus;
import tn.bureauemploi.applicationservice.entity.InterviewStatus;
import tn.bureauemploi.applicationservice.exception.ConflictException;
import tn.bureauemploi.applicationservice.exception.ForbiddenOperationException;
import tn.bureauemploi.applicationservice.exception.InvalidRequestException;
import tn.bureauemploi.applicationservice.exception.ResourceNotFoundException;
import tn.bureauemploi.applicationservice.mapper.ApplicationMapper;
import tn.bureauemploi.applicationservice.messaging.OutboxService;
import tn.bureauemploi.applicationservice.repository.ApplicationCvRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationHistoryRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewEvaluationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewRepository;

/**
 * Business logic of applications (the controller only receives HTTP requests and calls this class).
 * Every method that writes is @Transactional: the application AND its history line are saved together,
 * or nothing is saved if something fails.
 */
@Service
public class ApplicationService {

	/** Statuses a recruiter may set with PATCH /status (SUBMITTED and WITHDRAWN are not theirs to set). */
	private static final Set<ApplicationStatus> RECRUITER_STATUSES = EnumSet.of(
			ApplicationStatus.UNDER_REVIEW, ApplicationStatus.SHORTLISTED, ApplicationStatus.INTERVIEWING,
			ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED);

	private final ApplicationRepository applicationRepository;
	private final ApplicationHistoryRepository historyRepository;
	private final InterviewRepository interviewRepository;
	private final InterviewEvaluationRepository evaluationRepository;
	private final JobOfferClient jobOfferClient;
	private final OutboxService outboxService;
	private final CvFileService cvFileService;
	private final ApplicationCvRepository cvRepository;

	public ApplicationService(ApplicationRepository applicationRepository,
			ApplicationHistoryRepository historyRepository, InterviewRepository interviewRepository,
			InterviewEvaluationRepository evaluationRepository, JobOfferClient jobOfferClient,
			OutboxService outboxService, CvFileService cvFileService, ApplicationCvRepository cvRepository) {
		this.cvFileService = cvFileService;
		this.cvRepository = cvRepository;
		this.applicationRepository = applicationRepository;
		this.historyRepository = historyRepository;
		this.interviewRepository = interviewRepository;
		this.evaluationRepository = evaluationRepository;
		this.jobOfferClient = jobOfferClient;
		this.outboxService = outboxService;
	}

	// =================================================================== candidate side

	/**
	 * A candidate applies to a job offer (scenario steps 3-4) with a CV of their dossier (MS1).
	 * The PDF is copied, so the recruiter always sees the version that was sent.
	 */
	@Transactional
	public ApplicationResponse submit(UUID candidateId, String candidateUsername, String candidateName,
			CreateApplicationRequest request) {
		CvFileService.CvFile file = cvFileService.readFromDossier(request.cvId());
		return submit(candidateId, candidateUsername, candidateName, request.jobOfferId(), request.coverLetter(), file);
	}

	/**
	 * POST /api/applications (multipart): the candidate applies with their CV as a PDF.
	 * The PDF is checked first (400 if it is not a PDF or is too big), then kept as the frozen
	 * version of the submitted CV.
	 */
	@Transactional
	public ApplicationResponse submitWithCv(UUID candidateId, String candidateUsername, String candidateName,
			UUID jobOfferId, String coverLetter, MultipartFile cv) {
		requireValidCoverLetter(coverLetter);
		CvFileService.CvFile file = cvFileService.read(cv);
		return submit(candidateId, candidateUsername, candidateName, jobOfferId, coverLetter, file);
	}

	/** Common part of both ways of applying: rules, application row, first history line, CV. */
	private ApplicationResponse submit(UUID candidateId, String candidateUsername, String candidateName,
			UUID jobOfferId, String coverLetter, CvFileService.CvFile file) {
		// MS2: the offer must be open (PUBLISHED)
		if (!jobOfferClient.isOpenForApplications(jobOfferId)) {
			throw new ConflictException("This job offer is not open for applications.");
		}
		// Rule: one application per candidate and per job offer
		if (applicationRepository.existsByCandidateIdAndJobOfferId(candidateId, jobOfferId)) {
			throw new ConflictException("You have already applied to this job offer.");
		}

		LocalDateTime now = LocalDateTime.now();
		Application application = new Application();
		application.setCandidateId(candidateId);
		// snapshot of the name, so recruiters and admins see a name instead of an id
		application.setCandidateUsername(candidateUsername);
		application.setCandidateName(candidateName);
		application.setJobOfferId(jobOfferId);
		application.setCoverLetter(blankToNull(coverLetter));
		application.setStatus(ApplicationStatus.SUBMITTED);
		application.setAppliedAt(now);
		// the copy of the CV gets its own id: the same CV can be sent to several offers
		application.setCvId(UUID.randomUUID());
		application.setSubmittedCvRef(CvFileService.reference(application.getCvId(), file.sha256()));

		// saveAndFlush: if two identical requests arrive together, the UNIQUE constraint fails here (-> 409)
		Application saved = applicationRepository.saveAndFlush(application);
		addHistory(saved, null, ApplicationStatus.SUBMITTED, candidateId.toString(), "Application submitted");
		cvFileService.attach(saved, file);
		return ApplicationMapper.toResponse(saved);
	}

	/** GET /api/applications/me */
	@Transactional(readOnly = true)
	public List<ApplicationResponse> findMine(UUID candidateId) {
		return applicationRepository.findByCandidateIdOrderByAppliedAtDesc(candidateId).stream()
				.map(ApplicationMapper::toResponse)
				.toList();
	}

	/** The candidate withdraws their own application, only before a final decision. */
	@Transactional
	public ApplicationResponse withdraw(UUID applicationId, UUID candidateId, String reason) {
		Application application = getOrThrow(applicationId);
		if (!application.getCandidateId().equals(candidateId)) {
			throw new ForbiddenOperationException("You can only withdraw your own applications.");
		}
		String comment = (reason == null || reason.isBlank()) ? "Withdrawn by the candidate" : reason;
		changeStatus(application, ApplicationStatus.WITHDRAWN, candidateId.toString(), comment);
		return ApplicationMapper.toResponse(application);
	}

	/**
	 * PUT /api/applications/{id}: the candidate replaces the CV (one of their dossier) and the cover letter.
	 * Allowed while it is SUBMITTED (not yet examined), or while an ADMIN warning is on it:
	 * correcting it then LIFTS the warning, and the recruiter sees it again.
	 */
	@Transactional
	public ApplicationResponse update(UUID applicationId, UUID candidateId, UpdateApplicationRequest request) {
		Application application = getOrThrow(applicationId);
		boolean correctingWarning = requireEditable(application, candidateId);
		cvFileService.attach(application, cvFileService.readFromDossier(request.cvId()));
		application.setCoverLetter(blankToNull(request.coverLetter()));
		if (correctingWarning) {
			application.clearWarning();   // corrected by the candidate: the recruiter sees it again
		}
		return ApplicationMapper.toResponse(application);   // saved at the end of the transaction
	}

	/**
	 * PUT /api/applications/{id} (multipart): new cover letter and, optionally, a new PDF CV.
	 * Same rules as update(): while SUBMITTED, or while warned (this lifts the warning).
	 */
	@Transactional
	public ApplicationResponse updateWithCv(UUID applicationId, UUID candidateId, String coverLetter,
			MultipartFile cv) {
		requireValidCoverLetter(coverLetter);
		Application application = getOrThrow(applicationId);
		boolean correctingWarning = requireEditable(application, candidateId);
		if (cv != null && !cv.isEmpty()) {
			cvFileService.attach(application, cvFileService.read(cv));
		}
		application.setCoverLetter(blankToNull(coverLetter));
		if (correctingWarning) {
			application.clearWarning();
		}
		return ApplicationMapper.toResponse(application);
	}

	/** GET /api/applications/{id}/cv: the PDF (candidate, recruiter of the offer, ADMIN). */
	@Transactional(readOnly = true)
	public ApplicationCv getCv(UUID applicationId, String userId, boolean isAdmin, boolean isRecruiter) {
		Application application = getOrThrow(applicationId);
		requireCanView(application, userId, isAdmin, isRecruiter);
		ApplicationCv cv = cvRepository.findByApplicationId(applicationId)
				.orElseThrow(() -> new ResourceNotFoundException("This application has no CV file."));
		cv.getData();   // load the bytes inside the transaction
		return cv;
	}

	/**
	 * The candidate may edit their own application while it is SUBMITTED, or while an ADMIN warning is on it.
	 * Returns true when the edit corrects a warning (the warning is then lifted).
	 */
	private boolean requireEditable(Application application, UUID candidateId) {
		if (!application.getCandidateId().equals(candidateId)) {
			throw new ForbiddenOperationException("You can only modify your own applications.");
		}
		boolean correctingWarning = application.isWarned() && !application.getStatus().isFinal();
		if (application.getStatus() != ApplicationStatus.SUBMITTED && !correctingWarning) {
			throw new ConflictException("An application can only be modified while it is SUBMITTED (current: "
					+ application.getStatus() + ")");
		}
		return correctingWarning;
	}

	private static void requireValidCoverLetter(String coverLetter) {
		if (coverLetter != null && coverLetter.length() > 5000) {
			throw new InvalidRequestException("coverLetter must be at most 5000 characters");
		}
	}

	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.trim();
	}

	/**
	 * DELETE /api/applications/{id} (CANDIDAT owner): the application disappears for everybody
	 * (candidate, recruiter, admin), with its history, interviews and evaluations.
	 * Only while the recruiter has not opened it (SUBMITTED), or to answer a warning. After that the candidate
	 * can only withdraw it: otherwise a refused candidate could delete the refusal and apply again.
	 */
	@Transactional
	public void deleteByCandidate(UUID applicationId, UUID candidateId) {
		Application application = getOrThrow(applicationId);
		if (!application.getCandidateId().equals(candidateId)) {
			throw new ForbiddenOperationException("You can only delete your own applications.");
		}
		boolean answersWarning = application.isWarned() && !application.getStatus().isFinal();
		if (application.getStatus() != ApplicationStatus.SUBMITTED && !answersWarning) {
			throw new ConflictException("The recruiter has already opened this application: you can only withdraw it.");
		}
		deleteEverything(application, candidateId.toString(), "Deleted by the candidate");
	}

	// =================================================================== recruiter side

	/**
	 * GET /api/applications/job/{jobId}: applications to one job offer.
	 * The recruiter must own the offer; ADMIN can look (supervision).
	 */
	@Transactional(readOnly = true)
	public List<ApplicationResponse> findByJobOffer(UUID jobOfferId, String userId, boolean isAdmin) {
		if (!isAdmin) {
			requireRecruiterOwnsOffer(jobOfferId, userId);
		}
		return applicationRepository.findByJobOfferIdOrderByAppliedAtDesc(jobOfferId).stream()
				.filter(a -> isAdmin || !a.isWarned())   // a warned application is hidden from the recruiter
				.map(ApplicationMapper::toResponse)
				.toList();
	}

	/**
	 * GET /api/applications/received (RECRUTEUR): every application sent to the job offers of this
	 * recruiter, the closed ones included. Warned applications are hidden.
	 */
	@Transactional(readOnly = true)
	public List<ApplicationResponse> findReceived(String recruiterId) {
		List<Application> applications = applicationRepository.findByWarnedFalseOrderByAppliedAtDesc();
		Set<UUID> offers = applications.stream().map(Application::getJobOfferId).collect(Collectors.toSet());
		Set<UUID> mine = jobOfferClient.ownedAmong(offers, recruiterId);
		return applications.stream()
				.filter(a -> mine.contains(a.getJobOfferId()))
				.map(ApplicationMapper::toResponse)
				.toList();
	}

	/**
	 * PATCH /api/applications/{id}/status: the recruiter of the offer moves the application forward
	 * (SUBMITTED -> UNDER_REVIEW -> SHORTLISTED -> INTERVIEWING -> ACCEPTED) or rejects it.
	 */
	@Transactional
	public ApplicationResponse updateStatus(UUID applicationId, String recruiterId,
			ApplicationStatus newStatus, String comment) {
		if (!RECRUITER_STATUSES.contains(newStatus)) {
			throw new InvalidRequestException("A recruiter cannot set the status " + newStatus);
		}
		if (newStatus == ApplicationStatus.REJECTED && (comment == null || comment.isBlank())) {
			throw new InvalidRequestException("Write the reason: the candidate will read it.");
		}
		Application application = getOrThrow(applicationId);
		requireRecruiterAccess(application, recruiterId);
		changeStatus(application, newStatus, recruiterId, comment);
		return ApplicationMapper.toResponse(application);
	}

	// =================================================================== admin

	/** GET /api/applications (ADMIN): every application, optionally only one status. */
	@Transactional(readOnly = true)
	public List<ApplicationResponse> findAll(ApplicationStatus status) {
		List<Application> applications = status == null
				? applicationRepository.findAllByOrderByAppliedAtDesc()
				: applicationRepository.findByStatusOrderByAppliedAtDesc(status);
		return applications.stream().map(ApplicationMapper::toResponse).toList();
	}

	/**
	 * POST /api/applications/{id}/warning (ADMIN): puts a warning with a reason.
	 * The recruiter no longer sees the application; the candidate sees the reason
	 * and can edit it (which lifts the warning) or delete it.
	 */
	@Transactional
	public ApplicationResponse warn(UUID applicationId, String adminId, String reason) {
		Application application = getOrThrow(applicationId);
		if (application.getStatus().isFinal()) {
			throw new ConflictException("A warning can only be put on an application in progress (current: "
					+ application.getStatus() + ")");
		}
		application.warn(reason.trim(), adminId);
		outboxService.recordWarning(application, adminId);   // the candidate gets a notification
		return ApplicationMapper.toResponse(application);
	}

	/** DELETE /api/applications/{id}/warning (ADMIN): lifts the warning, the recruiter sees it again. */
	@Transactional
	public ApplicationResponse liftWarning(UUID applicationId) {
		Application application = getOrThrow(applicationId);
		application.clearWarning();
		return ApplicationMapper.toResponse(application);
	}

	// =================================================================== account of the candidate (MS0)

	/** The candidate changed their name in "My profile": the copy kept here follows. */
	@Transactional
	public void renameCandidate(UUID candidateId, String username, String fullName) {
		for (Application application : applicationRepository.findByCandidateIdOrderByAppliedAtDesc(candidateId)) {
			application.setCandidateUsername(username);
			application.setCandidateName(fullName);
		}
	}

	/** The account of the candidate was deleted: their applications and CVs are erased. */
	@Transactional
	public void deleteAllOf(UUID candidateId) {
		applicationRepository.findByCandidateIdOrderByAppliedAtDesc(candidateId)
				.forEach(a -> deleteEverything(a, candidateId.toString(), "Account deleted"));
	}

	// =================================================================== shared

	/** GET /api/applications/{id}: one application (its candidate, the recruiter of the offer, ADMIN). */
	@Transactional(readOnly = true)
	public ApplicationResponse findById(UUID applicationId, String userId, boolean isAdmin, boolean isRecruiter) {
		Application application = getOrThrow(applicationId);
		requireCanView(application, userId, isAdmin, isRecruiter);
		return ApplicationMapper.toResponse(application);
	}

	/**
	 * Status history. Allowed for: the candidate who owns the application,
	 * the recruiter who owns the job offer, and ADMIN.
	 */
	@Transactional(readOnly = true)
	public List<ApplicationHistoryResponse> history(UUID applicationId, String userId,
			boolean isAdmin, boolean isRecruiter) {
		Application application = getOrThrow(applicationId);
		requireCanView(application, userId, isAdmin, isRecruiter);
		return historyRepository.findByApplicationIdOrderByChangedAtAsc(applicationId).stream()
				.map(ApplicationMapper::toResponse)
				.toList();
	}

	// ------------------------------------------------------------------ helpers (also used by InterviewService)

	public Application getOrThrow(UUID applicationId) {
		return applicationRepository.findById(applicationId)
				.orElseThrow(() -> new ResourceNotFoundException("Application " + applicationId + " not found"));
	}

	/**
	 * Read access: ADMIN, the candidate of the application, or the recruiter who owns the job offer.
	 * While an ADMIN warning is on it, the recruiter does not see it at all (404).
	 */
	public void requireCanView(Application application, String userId, boolean isAdmin, boolean isRecruiter) {
		if (isAdmin || application.getCandidateId().toString().equals(userId)) {
			return;
		}
		if (isRecruiter) {
			requireRecruiterAccess(application, userId);
			return;
		}
		throw new ForbiddenOperationException("You are not allowed to see this application.");
	}

	/**
	 * Before any action of a recruiter on an application: it must not be warned (then it is hidden: 404),
	 * and the job offer must belong to the recruiter (403).
	 */
	public void requireRecruiterAccess(Application application, String recruiterId) {
		if (application.isWarned()) {
			throw new ResourceNotFoundException("Application " + application.getId() + " not found");
		}
		requireRecruiterOwnsOffer(application.getJobOfferId(), recruiterId);
	}

	/** MS3 document: "check the ownership of the offer before any action of the recruiter". */
	public void requireRecruiterOwnsOffer(UUID jobOfferId, String recruiterId) {
		if (!jobOfferClient.isOwnedBy(jobOfferId, recruiterId)) {
			throw new ForbiddenOperationException("You are not the recruiter of this job offer.");
		}
	}

	/**
	 * The ONLY place where a status changes: checks the transition rules, then writes the history.
	 * When the application reaches a final status (ACCEPTED, REJECTED, WITHDRAWN),
	 * its interviews that are still planned are cancelled.
	 */
	public void changeStatus(Application application, ApplicationStatus newStatus, String changedBy, String comment) {
		ApplicationStatus oldStatus = application.getStatus();
		if (!oldStatus.canMoveTo(newStatus)) {
			throw new ConflictException("Status change not allowed: " + oldStatus + " -> " + newStatus);
		}
		application.setStatus(newStatus);   // saved automatically at the end of the transaction
		addHistory(application, oldStatus, newStatus, changedBy, comment);

		if (newStatus.isFinal()) {
			interviewRepository.findByApplicationIdOrderByScheduledAtAsc(application.getId()).stream()
					.filter(i -> i.getStatus().isOpen())
					.forEach(i -> i.cancel("SYSTEM"));   // the decision closed the application
		}
	}

	/**
	 * Removes the application and everything attached to it (evaluations, interviews, history),
	 * children first because of the foreign keys. An ApplicationDeleted event goes to the outbox.
	 */
	private void deleteEverything(Application application, String deletedBy, String comment) {
		UUID applicationId = application.getId();
		var interviews = interviewRepository.findByApplicationIdOrderByScheduledAtAsc(applicationId);
		interviews.forEach(i -> evaluationRepository.findByInterviewId(i.getId()).ifPresent(evaluationRepository::delete));
		interviewRepository.deleteAll(interviews);
		historyRepository.deleteAll(historyRepository.findByApplicationIdOrderByChangedAtAsc(applicationId));
		cvRepository.findByApplicationId(applicationId).ifPresent(cvRepository::delete);
		outboxService.recordDeletion(application, deletedBy, comment);
		applicationRepository.delete(application);
	}

	/**
	 * Writes the history line AND the event for RabbitMQ (outbox), in the same transaction.
	 * Every status change therefore produces exactly one event (e.g. ApplicationAccepted for MS5).
	 */
	private void addHistory(Application application, ApplicationStatus oldStatus, ApplicationStatus newStatus,
			String changedBy, String comment) {
		ApplicationHistory line = new ApplicationHistory();
		line.setApplication(application);
		line.setOldStatus(oldStatus);
		line.setNewStatus(newStatus);
		line.setChangedBy(changedBy);
		line.setChangedAt(LocalDateTime.now());
		line.setComment(comment);
		historyRepository.save(line);

		outboxService.recordStatusChange(application, oldStatus, newStatus, changedBy, comment);
	}
}
