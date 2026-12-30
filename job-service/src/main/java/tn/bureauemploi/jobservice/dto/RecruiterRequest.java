package tn.bureauemploi.jobservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecruiterRequest(
	@NotBlank @Size(max = 100) String firstName,
	@NotBlank @Size(max = 100) String lastName,
	@NotBlank @Size(max = 150) String companyName,
	@NotBlank @Size(max = 50) String registrationNumber,
	@NotBlank @Size(max = 100) String companySector,
	@NotBlank @Size(max = 255) String address
) {
}
