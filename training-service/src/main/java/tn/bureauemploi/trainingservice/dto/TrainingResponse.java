package tn.bureauemploi.trainingservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.trainingservice.enums.TrainingStatus;

public record TrainingResponse(
		UUID id,
		String title,
		String description,
		String category,
		int durationHours,
		String prerequisites,
		TrainingStatus status,
		UUID trainerId,
		String trainerName,
		LocalDateTime createdAt) {
}
