package tn.bureauemploi.applicationservice.service;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.applicationservice.client.JobOfferClient;
import tn.bureauemploi.applicationservice.dto.ApplicationHistoryResponse;
import tn.bureauemploi.applicationservice.dto.ApplicationResponse;
import tn.bureauemploi.applicationservice.dto.CreateApplicationRequest;
import tn.bureauemploi.applicationservice.entity.Application;
import tn.bureauemploi.applicationservice.entity.ApplicationHistory;
import tn.bureauemploi.applicationservice.entity.ApplicationStatus;
import tn.bureauemploi.applicationservice.entity.InterviewStatus;
import tn.bureauemploi.applicationservice.exception.ConflictException;
import tn.bureauemploi.applicationservice.exception.ForbiddenOperationException;
import tn.bureauemploi.applicationservice.exception.InvalidRequestException;
import tn.bureauemploi.applicationservice.exception.ResourceNotFoundException;
import tn.bureauemploi.applicationservice.mapper.ApplicationMapper;
import tn.bureauemploi.applicationservice.messaging.OutboxService;
import tn.bureauemploi.applicationservice.repository.ApplicationHistoryRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationRepository;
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
	private final JobOfferClient jobOfferClient;
	private final OutboxService outboxService;

	public ApplicationService(ApplicationRepository applicationRepository,
			ApplicationHistoryRepository historyRepository, InterviewRepository interviewRepository,
			JobOfferClient jobOfferClient, OutboxService outboxService) {
		this.applicationRepository = applicationRepository;
		this.historyRepository = historyRepository;
		this.interviewRepository = interviewRepository;
		this.jobOfferClient = jobOfferClient;
		this.outboxService = outboxService;
	}

	// =================================================================== candidate side

	/**
	 * A candidate applies to a job offer (scenario steps 3-4).
	 * TODO MS1: check that the CV belongs to the candidate and get its immutable version.
	 */
	@Transactional
	public ApplicationResponse submit(UUID candidateId, CreateApplicationRequest request) {
		// MS2: the offer must be open (PUBLISHED)
		if (!jobOfferClient.isOpenForApplications(request.jobOfferId())) {
			throw new ConflictException("This job offer is not open for applications.");
		}
		// Rule: one application per candidate and per job offer
		if (applicationRepository.existsByCandidateIdAndJobOfferId(candidateId, request.jobOfferId())) {
			throw new ConflictException("You have already applied to this job offer.");
		}

		LocalDateTime now = LocalDateTime.now();
		Application application = new Application();
		application.setCandidateId(candidateId);
		application.setJobOfferId(request.jobOfferId());
		application.setCvId(request.cvId());
		application.setCoverLetter(request.coverLetter());
		application.setStatus(ApplicationStatus.SUBMITTED);
		application.setAppliedAt(now);
		// Frozen reference to the submitted CV. TODO MS1: use the immutable CV version returned by MS1.
		application.setSubmittedCvRef("cv:" + request.cvId() + "@" + now);

		// saveAndFlush: if two identical requests arrive together, the UNIQUE constraint fails here (-> 409)
		Application saved = applicationRepository.saveAndFlush(application);
		addHistory(saved, null, ApplicationStatus.SUBMITTED, candidateId.toString(), "Application submitted");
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
		Application application = getOrThrow(applicationId);
		requireRecruiterOwnsOffer(application.getJobOfferId(), recruiterId);
		changeStatus(application, newStatus, recruiterId, comment);
		return ApplicationMapper.toResponse(application);
	}

	// =================================================================== shared

	/**
	 * Status history. Allowed for: the candidate who owns the application,
	 * the recruiter who owns the job offer, and ADMIN.
	 */
	@Transactional(readOnly = true)
	public List<ApplicationHistoryResponse> history(UUID applicationId, String userId,
			boolean isAdmin, boolean isRecruiter) {
		Application application = getOrThrow(applicationId);
		boolean allowed = isAdmin
				|| application.getCandidateId().toString().equals(userId)
				|| (isRecruiter && jobOfferClient.isOwnedBy(application.getJobOfferId(), userId));
		if (!allowed) {
			throw new ForbiddenOperationException("You are not allowed to see this application.");
		}
		return historyRepository.findByApplicationIdOrderByChangedAtAsc(applicationId).stream()
				.map(ApplicationMapper::toResponse)
				.toList();
	}

	// ------------------------------------------------------------------ helpers (also used by InterviewService)

	public Application getOrThrow(UUID applicationId) {
		return applicationRepository.findById(applicationId)
				.orElseThrow(() -> new ResourceNotFoundException("Application " + applicationId + " not found"));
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
					.filter(i -> i.getStatus() == InterviewStatus.SCHEDULED || i.getStatus() == InterviewStatus.CONFIRMED)
					.forEach(i -> i.setStatus(InterviewStatus.CANCELLED));
		}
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
