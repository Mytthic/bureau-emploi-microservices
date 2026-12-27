package tn.bureauemploi.trainingservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The Keycloak id is NOT here: it is read from the token, nobody can create a profile for someone else. */
public record TrainerRequest(
		@NotBlank @Size(max = 100) String firstName,
		@NotBlank @Size(max = 100) String lastName,
		@NotBlank @Size(max = 150) String specialty,
		@Size(max = 255) String qualification) {
}
