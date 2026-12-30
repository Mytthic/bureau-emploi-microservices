package tn.bureauemploi.reputationservice.dto;

import java.util.UUID;

/**
 * What the API returns for an agent.
 * We never return the @Entity directly: the DTO decides exactly what is visible.
 */
public record AgentResponse(
		UUID id,
		UUID keycloakUserId,
		String firstName,
		String lastName,
		String specialty,
		boolean active,
		boolean accountActive,
		/** Requests, complaints and follow-ups this agent still has to finish. */
		long openCases) {
}
