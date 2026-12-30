package tn.bureauemploi.jobservice.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import tn.bureauemploi.jobservice.entity.JobOfferStatus;

public record JobOfferResponse(
	UUID id,
	String title,
	String description,
	String location,
	String contractType,
	Double salaryMin,
	Double salaryMax,
	LocalDate deadline,
	JobOfferStatus status,
	/** The Keycloak id of the recruiter, as in JobOfferSummary: MS5 stores the reviews of a company with it. */
	UUID recruiterId,
	String companyName,
	UUID categoryId,
	String categoryName,
	List<RequiredSkillResponse> requiredSkills,
	Instant publishedAt,
	/** Only while the offer is refused: what the recruiter must correct. */
	String rejectionReason
) {
}
