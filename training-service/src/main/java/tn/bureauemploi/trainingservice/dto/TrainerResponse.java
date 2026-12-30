package tn.bureauemploi.trainingservice.dto;

import java.util.UUID;

/** active = decided by the admin here. accountActive = the account itself (MS0) is not blocked or deleted. */
public record TrainerResponse(
		UUID id,
		UUID keycloakUserId,
		String firstName,
		String lastName,
		String specialty,
		String qualification,
		boolean active,
		boolean accountActive) {
}
