package tn.bureauemploi.jobservice.dto;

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
	UUID recruiterId,
	String companyName,
	UUID categoryId,
	String categoryName,
	List<RequiredSkillResponse> requiredSkills
) {
}
