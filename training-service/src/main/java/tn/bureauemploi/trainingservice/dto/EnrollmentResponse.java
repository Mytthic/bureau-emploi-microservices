package tn.bureauemploi.trainingservice.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.trainingservice.enums.EnrollmentStatus;
import tn.bureauemploi.trainingservice.enums.FinalResult;
import tn.bureauemploi.trainingservice.enums.SessionMode;

/** certificateId is null until the certificate is generated. meetingLink: only while the seat is valid. */
public record EnrollmentResponse(
		UUID id,
		UUID sessionId,
		UUID trainingId,
		String trainingTitle,
		LocalDate startDate,
		LocalDate endDate,
		UUID candidateId,
		String candidateName,
		LocalDateTime enrollmentDate,
		EnrollmentStatus status,
		int progressPercentage,
		FinalResult finalResult,
		UUID certificateId,
		String trainerName,
		SessionMode mode,
		String location,
		String meetingLink) {
}
