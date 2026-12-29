package tn.bureauemploi.applicationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.applicationservice.entity.ApplicationStatus;

/** What the API returns for an application (we never return the @Entity directly). */
public record ApplicationResponse(
		UUID id,
		UUID candidateId,
		String candidateUsername,
		String candidateName,
		UUID jobOfferId,
		UUID cvId,
		String cvFileName,
		String submittedCvRef,
		String coverLetter,
		ApplicationStatus status,
		LocalDateTime appliedAt,
		boolean warned,
		String warningReason,
		LocalDateTime warnedAt) {
}
