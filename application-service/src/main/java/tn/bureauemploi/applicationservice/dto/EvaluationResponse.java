package tn.bureauemploi.applicationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.applicationservice.entity.Recommendation;

public record EvaluationResponse(
		UUID id,
		UUID interviewId,
		Integer score,
		String feedback,
		Recommendation recommendation,
		String evaluatorKeycloakId,
		LocalDateTime evaluatedAt) {
}
