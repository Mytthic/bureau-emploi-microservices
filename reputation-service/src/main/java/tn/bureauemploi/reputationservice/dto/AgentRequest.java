package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * What an agent sends to create her profile: POST /api/agents/me
 * { "firstName": "Nadia", "lastName": "Ben Salah", "specialty": "Working conditions" }
 *
 * A record = a small immutable class: Java writes the constructor, getters, equals...
 * The keycloakUserId is NOT in the body: we take it from the token (nobody can fake it).
 */
public record AgentRequest(
		@NotBlank(message = "firstName is required") @Size(max = 100) String firstName,
		@NotBlank(message = "lastName is required") @Size(max = 100) String lastName,
		@Size(max = 150) String specialty) {
}
