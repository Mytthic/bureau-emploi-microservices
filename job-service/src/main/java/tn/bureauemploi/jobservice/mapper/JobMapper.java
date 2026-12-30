package tn.bureauemploi.jobservice.mapper;

import java.util.Comparator;

import org.springframework.stereotype.Component;

import tn.bureauemploi.jobservice.dto.CompanyResponse;
import tn.bureauemploi.jobservice.dto.JobOfferHistoryResponse;
import tn.bureauemploi.jobservice.dto.JobOfferResponse;
import tn.bureauemploi.jobservice.dto.JobOfferSummary;
import tn.bureauemploi.jobservice.dto.RecruiterResponse;
import tn.bureauemploi.jobservice.dto.RequiredSkillResponse;
import tn.bureauemploi.jobservice.entity.JobOffer;
import tn.bureauemploi.jobservice.entity.JobOfferHistory;
import tn.bureauemploi.jobservice.entity.JobOfferStatus;
import tn.bureauemploi.jobservice.entity.Recruiter;

@Component
public class JobMapper {
	public RecruiterResponse toRecruiter(Recruiter recruiter) {
		return new RecruiterResponse(
				recruiter.getId(), recruiter.getKeycloakUserId(), recruiter.getFirstName(), recruiter.getLastName(),
				recruiter.getCompanyName(), recruiter.getRegistrationNumber(), recruiter.getCompanySector(),
				recruiter.getAddress(), recruiter.getVerificationStatus(), recruiter.getRejectionReason());
	}

	public CompanyResponse toCompany(Recruiter recruiter) {
		return new CompanyResponse(recruiter.getKeycloakUserId(), recruiter.getCompanyName(),
				recruiter.getCompanySector());
	}

	public JobOfferResponse toJobOffer(JobOffer offer) {
		var skills = offer.getRequiredSkills().stream()
				.sorted(Comparator.comparing(skill -> skill.getSkillCode()))
				.map(skill -> new RequiredSkillResponse(skill.getId(), skill.getSkillCode(), skill.getSkillName(),
						skill.getRequiredLevel(), skill.isMandatory()))
				.toList();
		return new JobOfferResponse(
				offer.getId(), offer.getTitle(), offer.getDescription(), offer.getLocation(), offer.getContractType(),
				offer.getSalaryMin(), offer.getSalaryMax(), offer.getDeadline(), offer.getStatus(),
				offer.getRecruiter().getKeycloakUserId(), offer.getRecruiter().getCompanyName(),
				offer.getCategory().getId(), offer.getCategory().getName(), skills,
				offer.lastChangeTo(JobOfferStatus.PUBLISHED).map(JobOfferHistory::getChangedAt).orElse(null),
				offer.getStatus() == JobOfferStatus.REJECTED
						? offer.lastChangeTo(JobOfferStatus.REJECTED).map(JobOfferHistory::getReason).orElse(null)
						: null);
	}

	public JobOfferSummary toSummary(JobOffer offer) {
		return new JobOfferSummary(offer.getId(), offer.getTitle(), offer.getRecruiter().getCompanyName(),
				offer.getRecruiter().getKeycloakUserId(), offer.acceptsApplications());
	}

	public JobOfferHistoryResponse toHistory(JobOfferHistory history) {
		return new JobOfferHistoryResponse(history.getId(), history.getOldStatus(), history.getNewStatus(),
				history.getChangedBy(), history.getChangedAt(), history.getReason());
	}
}
