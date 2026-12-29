package tn.bureauemploi.jobservice.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record JobOfferRequest(
	@NotBlank String title,
	@NotBlank String description,
	@NotBlank String location,
	@NotBlank String contractType,
	@PositiveOrZero Double salaryMin,
	@PositiveOrZero Double salaryMax,
	@FutureOrPresent LocalDate deadline,
	@NotNull UUID categoryId,
	@Valid List<RequiredSkillRequest> requiredSkills
) {
}
