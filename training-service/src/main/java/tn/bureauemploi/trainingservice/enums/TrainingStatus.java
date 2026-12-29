package tn.bureauemploi.trainingservice.enums;

/**
 * Life of a training: DRAFT -> APPROVED (by the admin) -> PUBLISHED (visible to everyone) -> ARCHIVED.
 * Editing an APPROVED training sends it back to DRAFT: the admin must approve the new text.
 */
public enum TrainingStatus {
	DRAFT, APPROVED, PUBLISHED, ARCHIVED
}
