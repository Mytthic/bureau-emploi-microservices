package tn.bureauemploi.jobservice.dto;

import jakarta.validation.constraints.NotBlank;

public record RecruiterRequest(
	@NotBlank String firstName,
	@NotBlank String lastName,
	@NotBlank String companyName,
	@NotBlank String registrationNumber,
	@NotBlank String companySector,
	@NotBlank String address
) {
}
