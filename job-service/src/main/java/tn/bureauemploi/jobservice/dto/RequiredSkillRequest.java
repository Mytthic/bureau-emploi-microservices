package tn.bureauemploi.jobservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RequiredSkillRequest(
	@NotBlank @Size(max = 100) String skillCode,
	@NotBlank @Size(max = 100) String skillName,
	@Min(1) @Max(5) Integer requiredLevel,
	boolean mandatory
) {
}
