package tn.bureauemploi.applicationservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.bureauemploi.applicationservice.entity.Recommendation;

/**
 * Body of POST /api/interviews/{id}/evaluation (recruiter), e.g.
 * { "score": 85, "feedback": "Very good technical level", "recommendation": "RECOMMENDED" }
 */
public record EvaluationRequest(

		@NotNull(message = "score is required")
		@Min(value = 0, message = "score must be between 0 and 100")
		@Max(value = 100, message = "score must be between 0 and 100")
		Integer score,

		@Size(max = 5000, message = "feedback must be at most 5000 characters")
		String feedback,

		@NotNull(message = "recommendation is required (RECOMMENDED, NEUTRAL or NOT_RECOMMENDED)")
		Recommendation recommendation) {
}
