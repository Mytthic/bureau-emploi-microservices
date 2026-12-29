package tn.bureauemploi.applicationservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import tn.bureauemploi.applicationservice.entity.ApplicationStatus;

/** One line of the status history. */
public record ApplicationHistoryResponse(
		UUID id,
		ApplicationStatus oldStatus,
		ApplicationStatus newStatus,
		String changedBy,
		LocalDateTime changedAt,
		String comment) {
}
