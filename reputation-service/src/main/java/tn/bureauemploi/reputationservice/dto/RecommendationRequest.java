package tn.bureauemploi.reputationservice.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/recommendations:
 * { "candidateId": "...", "professionalRelationship": "His manager at TechSolutions (2023-2025)",
 *   "content": "Ahmed is reliable and..." }
 */
public record RecommendationRequest(
		@NotNull(message = "candidateId is required") UUID candidateId,
		@NotBlank(message = "professionalRelationship is required") @Size(max = 255) String professionalRelationship,
		@NotBlank(message = "content is required") @Size(max = 2000) String content) {
}
