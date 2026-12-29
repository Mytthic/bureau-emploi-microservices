package tn.bureauemploi.trainingservice.dto;

import java.time.LocalDate;
import java.util.UUID;

import tn.bureauemploi.trainingservice.enums.SessionMode;
import tn.bureauemploi.trainingservice.enums.SessionStatus;

public record SessionResponse(
		UUID id,
		UUID trainingId,
		String trainingTitle,
		UUID trainerId,
		String trainerName,
		LocalDate startDate,
		LocalDate endDate,
		int capacity,
		int seatsTaken,
		int seatsLeft,
		String location,
		SessionMode mode,
		SessionStatus status) {
}
