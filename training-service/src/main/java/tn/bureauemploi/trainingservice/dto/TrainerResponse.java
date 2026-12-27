package tn.bureauemploi.trainingservice.dto;

import java.util.UUID;

public record TrainerResponse(
		UUID id,
		UUID keycloakUserId,
		String firstName,
		String lastName,
		String specialty,
		String qualification,
		boolean active) {
}
