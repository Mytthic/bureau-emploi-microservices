package tn.bureauemploi.jobservice.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.jobservice.dto.CategoryRequest;
import tn.bureauemploi.jobservice.dto.CategoryResponse;
import tn.bureauemploi.jobservice.dto.JobOfferRequest;
import tn.bureauemploi.jobservice.dto.ModerationRequest;
import tn.bureauemploi.jobservice.dto.RecruiterRequest;
import tn.bureauemploi.jobservice.exception.ApiException;
import tn.bureauemploi.jobservice.entity.JobCategory;
import tn.bureauemploi.jobservice.entity.JobOffer;
import tn.bureauemploi.jobservice.entity.JobOfferHistory;
import tn.bureauemploi.jobservice.entity.JobOfferStatus;
import tn.bureauemploi.jobservice.entity.Recruiter;
import tn.bureauemploi.jobservice.entity.RequiredSkill;
import tn.bureauemploi.jobservice.entity.VerificationStatus;
import tn.bureauemploi.jobservice.messaging.JobOfferEventPublisher;
import tn.bureauemploi.jobservice.repository.JobCategoryRepository;
import tn.bureauemploi.jobservice.repository.JobOfferRepository;
import tn.bureauemploi.jobservice.repository.RecruiterRepository;

@Service
@Transactional
public class JobService {
	private final RecruiterRepository recruiterRepository;
	private final JobOfferRepository jobOfferRepository;
	private final JobCategoryRepository categoryRepository;
	private final JobOfferEventPublisher eventPublisher;

	public JobService(RecruiterRepository recruiterRepository, JobOfferRepository jobOfferRepository,
			JobCategoryRepository categoryRepository, JobOfferEventPublisher eventPublisher) {
		this.recruiterRepository = recruiterRepository;
		this.jobOfferRepository = jobOfferRepository;
		this.categoryRepository = categoryRepository;
		this.eventPublisher = eventPublisher;
	}

	@Transactional(readOnly = true)
	public List<Recruiter> pendingRecruiters() {
		return recruiterRepository.findByVerificationStatus(VerificationStatus.PENDING);
	}

	@Transactional(readOnly = true)
	public List<Recruiter> verifiedCompanies() {
		return recruiterRepository.findByVerificationStatusOrderByCompanyNameAsc(VerificationStatus.VERIFIED);
	}

	public Recruiter createOrUpdateRecruiter(UUID userId, RecruiterRequest request) {
		Recruiter recruiter = recruiterRepository.findByKeycloakUserId(userId).orElseGet(Recruiter::new);
		boolean registrationNumberInUse = recruiter.getId() == null
				? recruiterRepository.existsByRegistrationNumber(request.registrationNumber())
				: recruiterRepository.existsByRegistrationNumberAndIdNot(request.registrationNumber(), recruiter.getId());
		if (registrationNumberInUse) {
			throw new ApiException(HttpStatus.CONFLICT, "Registration number already exists");
		}
		recruiter.setKeycloakUserId(userId);
		recruiter.setFirstName(request.firstName());
		recruiter.setLastName(request.lastName());
		recruiter.setCompanyName(request.companyName());
		recruiter.setRegistrationNumber(request.registrationNumber());
		recruiter.setCompanySector(request.companySector());
		recruiter.setAddress(request.address());
		if (recruiter.getVerificationStatus() == VerificationStatus.REJECTED) {
			recruiter.setVerificationStatus(VerificationStatus.PENDING);
		}
		return recruiterRepository.save(recruiter);
	}

	@Transactional(readOnly = true)
	public Recruiter getRecruiter(UUID userId) {
		return recruiterRepository.findByKeycloakUserId(userId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recruiter profile not found"));
	}

	public Recruiter verifyRecruiter(UUID recruiterId) {
		Recruiter recruiter = recruiterRepository.findById(recruiterId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recruiter not found"));
		recruiter.setVerificationStatus(VerificationStatus.VERIFIED);
		return recruiterRepository.save(recruiter);
	}

	public Recruiter rejectRecruiter(UUID recruiterId) {
		Recruiter recruiter = recruiterRepository.findById(recruiterId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recruiter not found"));
		recruiter.setVerificationStatus(VerificationStatus.REJECTED);
		return recruiterRepository.save(recruiter);
	}

	public CategoryResponse createCategory(CategoryRequest request) {
		if (categoryRepository.existsByName(request.name())) {
			throw new ApiException(HttpStatus.CONFLICT, "Category name already exists");
		}
		JobCategory category = new JobCategory();
		category.setName(request.name());
		category.setDescription(request.description());
		category = categoryRepository.save(category);
		return new CategoryResponse(category.getId(), category.getName(), category.getDescription());
	}

	@Transactional(readOnly = true)
	public List<CategoryResponse> categories() {
		return categoryRepository.findAll().stream()
				.map(category -> new CategoryResponse(category.getId(), category.getName(), category.getDescription()))
				.toList();
	}

	public JobOffer createJob(UUID userId, JobOfferRequest request) {
		Recruiter recruiter = getRecruiter(userId);
		requireVerified(recruiter);
		validateOffer(request);
		JobCategory category = categoryRepository.findById(request.categoryId())
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"));
		JobOffer offer = new JobOffer();
		applyOffer(offer, request, category);
		offer.setRecruiter(recruiter);
		offer.setStatus(JobOfferStatus.DRAFT);
		return transition(offer, JobOfferStatus.DRAFT, userId, "Draft created");
	}

	public JobOffer updateJob(UUID userId, UUID jobId, JobOfferRequest request) {
		JobOffer offer = ownedOffer(userId, jobId);
		if (offer.getStatus() != JobOfferStatus.DRAFT && offer.getStatus() != JobOfferStatus.REJECTED) {
			throw new ApiException(HttpStatus.CONFLICT, "Offer must be DRAFT or REJECTED to perform this action");
		}
		validateOffer(request);
		JobCategory category = categoryRepository.findById(request.categoryId())
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"));
		applyOffer(offer, request, category);
		if (offer.getStatus() == JobOfferStatus.REJECTED) {
			return transition(offer, JobOfferStatus.DRAFT, userId, "Updated after rejection");
		}
		return jobOfferRepository.save(offer);
	}

	public JobOffer submit(UUID userId, UUID jobId) {
		JobOffer offer = ownedOffer(userId, jobId);
		requireStatus(offer, JobOfferStatus.DRAFT);
		return transition(offer, JobOfferStatus.PENDING, offer.getRecruiter().getKeycloakUserId(), "Submitted for approval");
	}

	public JobOffer approve(UUID userId, UUID jobId, ModerationRequest request) {
		JobOffer offer = jobOfferRepository.findById(jobId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found"));
		requireStatus(offer, JobOfferStatus.PENDING);
		return transition(offer, JobOfferStatus.APPROVED, userId, request == null ? null : request.reason());
	}

	public JobOffer reject(UUID userId, UUID jobId, ModerationRequest request) {
		JobOffer offer = jobOfferRepository.findById(jobId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found"));
		requireStatus(offer, JobOfferStatus.PENDING);
		return transition(offer, JobOfferStatus.REJECTED, userId, request == null ? null : request.reason());
	}

	public JobOffer publish(UUID userId, UUID jobId) {
		JobOffer offer = ownedOffer(userId, jobId);
		requireStatus(offer, JobOfferStatus.APPROVED);
		if (offer.getDeadline() != null && offer.getDeadline().isBefore(LocalDate.now())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Offer deadline is in the past");
		}
		offer = transition(offer, JobOfferStatus.PUBLISHED, userId, "Published");
		eventPublisher.publishPublished(offer.getId(), offer.getRecruiter().getId());
		return offer;
	}

	public JobOffer close(UUID userId, UUID jobId) {
		JobOffer offer = ownedOffer(userId, jobId);
		requireStatus(offer, JobOfferStatus.PUBLISHED);
		offer = transition(offer, JobOfferStatus.CLOSED, userId, "Closed");
		eventPublisher.publishClosed(offer.getId(), offer.getRecruiter().getId());
		return offer;
	}

	public void deleteDraft(UUID userId, UUID jobId) {
		JobOffer offer = ownedOffer(userId, jobId);
		if (offer.getStatus() != JobOfferStatus.DRAFT && offer.getStatus() != JobOfferStatus.REJECTED) {
			throw new ApiException(HttpStatus.CONFLICT, "Only draft or rejected offers can be deleted");
		}
		jobOfferRepository.delete(offer);
	}

	@Transactional(readOnly = true)
	public JobOffer getPublished(UUID jobId) {
		JobOffer offer = jobOfferRepository.findById(jobId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found"));
		if (!offer.acceptsApplications()) {
			throw new ApiException(HttpStatus.NOT_FOUND, "Published job offer not found");
		}
		return offer;
	}

	@Transactional(readOnly = true)
	public List<JobOffer> search(String title, String location, UUID categoryId) {
		return jobOfferRepository.findByStatus(JobOfferStatus.PUBLISHED).stream()
				.filter(offer -> offer.getDeadline() == null || !offer.getDeadline().isBefore(LocalDate.now()))
				.filter(offer -> title == null || offer.getTitle().toLowerCase().contains(title.toLowerCase()))
				.filter(offer -> location == null || offer.getLocation().toLowerCase().contains(location.toLowerCase()))
				.filter(offer -> categoryId == null || offer.getCategory().getId().equals(categoryId))
				.toList();
	}

	/** Offers by id, also the closed ones, but never a draft or an offer that is still being reviewed. */
	@Transactional(readOnly = true)
	public List<JobOffer> summaries(List<UUID> ids) {
		return jobOfferRepository.findAllById(ids).stream()
				.filter(offer -> offer.getStatus() == JobOfferStatus.PUBLISHED
						|| offer.getStatus() == JobOfferStatus.CLOSED
						|| offer.getStatus() == JobOfferStatus.EXPIRED)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<JobOffer> myOffers(UUID userId) {
		getRecruiter(userId);
		return jobOfferRepository.findByRecruiterKeycloakUserId(userId);
	}

	@Transactional(readOnly = true)
	public List<JobOffer> pendingOffers() {
		return jobOfferRepository.findByStatus(JobOfferStatus.PENDING);
	}

	@Transactional(readOnly = true)
	public List<JobOfferHistory> history(UUID userId, UUID jobId, boolean administrator) {
		JobOffer offer = jobOfferRepository.findById(jobId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found"));
		if (!administrator) {
			Recruiter recruiter = getRecruiter(userId);
			if (!offer.getRecruiter().getId().equals(recruiter.getId())) {
				throw new ApiException(HttpStatus.FORBIDDEN, "You can only view the history of your own offers");
			}
		}
		return offer.getHistories();
	}

	private JobOffer ownedOffer(UUID userId, UUID jobId) {
		Recruiter recruiter = getRecruiter(userId);
		JobOffer offer = jobOfferRepository.findById(jobId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found"));
		if (!offer.getRecruiter().getId().equals(recruiter.getId())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "You can only manage your own offers");
		}
		return offer;
	}

	private void requireVerified(Recruiter recruiter) {
		if (recruiter.getVerificationStatus() != VerificationStatus.VERIFIED) {
			throw new ApiException(HttpStatus.CONFLICT, "Recruiter must be verified by an administrator");
		}
	}

	private void requireStatus(JobOffer offer, JobOfferStatus status) {
		if (offer.getStatus() != status) {
			throw new ApiException(HttpStatus.CONFLICT,
					"Offer must be " + status + " to perform this action");
		}
	}

	private JobOffer transition(JobOffer offer, JobOfferStatus newStatus, UUID changedBy, String reason) {
		JobOfferHistory history = new JobOfferHistory();
		history.setOldStatus(offer.getStatus());
		history.setNewStatus(newStatus);
		history.setChangedBy(changedBy);
		history.setReason(reason);
		history.setJobOffer(offer);
		offer.getHistories().add(history);
		offer.setStatus(newStatus);
		return jobOfferRepository.save(offer);
	}

	private void validateOffer(JobOfferRequest request) {
		if (request.salaryMin() != null && request.salaryMax() != null
				&& request.salaryMin() > request.salaryMax()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "salaryMin cannot be greater than salaryMax");
		}
	}

	private void applyOffer(JobOffer offer, JobOfferRequest request, JobCategory category) {
		offer.setTitle(request.title());
		offer.setDescription(request.description());
		offer.setLocation(request.location());
		offer.setContractType(request.contractType());
		offer.setSalaryMin(request.salaryMin());
		offer.setSalaryMax(request.salaryMax());
		offer.setDeadline(request.deadline());
		offer.setCategory(category);
		offer.getRequiredSkills().clear();
		if (request.requiredSkills() != null) {
			request.requiredSkills().forEach(skillRequest -> {
				RequiredSkill skill = new RequiredSkill();
				skill.setSkillCode(skillRequest.skillCode());
				skill.setSkillName(skillRequest.skillName());
				skill.setRequiredLevel(skillRequest.requiredLevel());
				skill.setMandatory(skillRequest.mandatory());
				skill.setJobOffer(offer);
				offer.getRequiredSkills().add(skill);
			});
		}
	}
}
