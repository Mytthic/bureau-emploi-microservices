package tn.bureauemploi.trainingservice.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import tn.bureauemploi.trainingservice.enums.TrainingStatus;

/** rejectionReason: only for its trainer and the admin (these versions are never public). */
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
		LocalDateTime createdAt,
		List<String> skills,
		String rejectionReason) {
}
