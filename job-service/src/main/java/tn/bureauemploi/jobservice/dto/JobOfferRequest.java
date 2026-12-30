package tn.bureauemploi.jobservice.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.PositiveOrZero;

public record JobOfferRequest(
	@NotBlank @Size(max = 150) String title,
	@NotBlank @Size(max = 5000) String description,
	@NotBlank @Size(max = 100) String location,
	/** Same values as in the job preferences of the candidates (MS1). */
	@NotBlank @Pattern(regexp = "CDI|CDD|STAGE|FREELANCE|ALTERNANCE", message = "must be chosen in the list") String contractType,
	/** TND per month. */
	@PositiveOrZero @Max(100_000) Double salaryMin,
	@PositiveOrZero @Max(100_000) Double salaryMax,
	@FutureOrPresent LocalDate deadline,
	@NotNull UUID categoryId,
	@Valid @Size(max = 20) List<RequiredSkillRequest> requiredSkills
) {
}
