package tn.bureauemploi.jobservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record RequiredSkillRequest(
	@NotBlank String skillCode,
	@NotBlank String skillName,
	@Min(1) @Max(5) Integer requiredLevel,
	boolean mandatory
) {
}
