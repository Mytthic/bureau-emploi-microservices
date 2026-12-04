package tn.bureauemploi.applicationservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.applicationservice.dto.ApplicationHistoryResponse;
import tn.bureauemploi.applicationservice.dto.ApplicationResponse;
import tn.bureauemploi.applicationservice.dto.CreateApplicationRequest;
import tn.bureauemploi.applicationservice.entity.Application;
import tn.bureauemploi.applicationservice.entity.ApplicationHistory;
import tn.bureauemploi.applicationservice.entity.ApplicationStatus;
import tn.bureauemploi.applicationservice.exception.ConflictException;
import tn.bureauemploi.applicationservice.exception.ForbiddenOperationException;
import tn.bureauemploi.applicationservice.exception.ResourceNotFoundException;
import tn.bureauemploi.applicationservice.mapper.ApplicationMapper;
import tn.bureauemploi.applicationservice.repository.ApplicationHistoryRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationRepository;

/**
 * Business logic of applications (the controller only receives HTTP requests and calls this class).
 * Every method that writes is @Transactional: the application AND its history line are saved together,
 * or nothing is saved if something fails.
 */
@Service
public class ApplicationService {

	private final ApplicationRepository applicationRepository;
	private final ApplicationHistoryRepository historyRepository;

	public ApplicationService(ApplicationRepository applicationRepository,
			ApplicationHistoryRepository historyRepository) {
		this.applicationRepository = applicationRepository;
		this.historyRepository = historyRepository;
	}

	/**
	 * A candidate applies to a job offer (scenario steps 3-4).
	 * TODO step 5: check with MS1 that the CV belongs to the candidate, and with MS2 that the offer is PUBLISHED.
	 */
	@Transactional
	public ApplicationResponse submit(UUID candidateId, CreateApplicationRequest request) {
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
		// Frozen reference to the submitted CV. TODO step 5: use the immutable CV version returned by MS1.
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

	/**
	 * Status history. Allowed for the candidate who owns the application and for ADMIN.
	 * (The recruiter of the offer is added at step 3.)
	 */
	@Transactional(readOnly = true)
	public List<ApplicationHistoryResponse> history(UUID applicationId, UUID userId, boolean isAdmin) {
		Application application = getOrThrow(applicationId);
		if (!isAdmin && !application.getCandidateId().equals(userId)) {
			throw new ForbiddenOperationException("You are not allowed to see this application.");
		}
		return historyRepository.findByApplicationIdOrderByChangedAtAsc(applicationId).stream()
				.map(ApplicationMapper::toResponse)
				.toList();
	}

	// ------------------------------------------------------------------ helpers

	private Application getOrThrow(UUID applicationId) {
		return applicationRepository.findById(applicationId)
				.orElseThrow(() -> new ResourceNotFoundException("Application " + applicationId + " not found"));
	}

	/**
	 * The ONLY place where a status changes: checks the transition rules, then writes the history.
	 * Used by withdraw now, and by the recruiter's status changes at step 3.
	 */
	void changeStatus(Application application, ApplicationStatus newStatus, String changedBy, String comment) {
		ApplicationStatus oldStatus = application.getStatus();
		if (!oldStatus.canMoveTo(newStatus)) {
			throw new ConflictException("Status change not allowed: " + oldStatus + " -> " + newStatus);
		}
		application.setStatus(newStatus);   // saved automatically at the end of the transaction
		addHistory(application, oldStatus, newStatus, changedBy, comment);
	}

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
	}
}
