package tn.bureauemploi.jobservice.dto;

import java.time.Instant;
import java.util.UUID;

import tn.bureauemploi.jobservice.entity.JobOfferStatus;

public record JobOfferHistoryResponse(
	UUID id,
	JobOfferStatus oldStatus,
	JobOfferStatus newStatus,
	UUID changedBy,
	Instant changedAt,
	String reason
) {
}
