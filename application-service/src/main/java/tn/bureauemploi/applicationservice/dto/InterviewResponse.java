package tn.bureauemploi.applicationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.applicationservice.entity.ApplicationStatus;
import tn.bureauemploi.applicationservice.entity.InterviewMode;
import tn.bureauemploi.applicationservice.entity.InterviewStatus;

public record InterviewResponse(
		UUID id,
		UUID applicationId,
		UUID jobOfferId,
		String candidateUsername,
		String candidateName,
		ApplicationStatus applicationStatus,
		LocalDateTime scheduledAt,
		Integer durationMinutes,
		InterviewMode mode,
		InterviewStatus status,
		String meetingLink,
		String location,
		String rescheduleReason,
		LocalDateTime proposedAt,
		String cancelledBy,
		String recruiterKeycloakId,
		/** The recruiter has written the evaluation. */
		boolean evaluated) {
}
