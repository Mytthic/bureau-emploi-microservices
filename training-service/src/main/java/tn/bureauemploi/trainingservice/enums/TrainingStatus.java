package tn.bureauemploi.trainingservice.enums;

/**
 * Life of a training:
 * DRAFT (the trainer writes) -> SUBMITTED (waits for the admin) -> APPROVED -> PUBLISHED -> ARCHIVED.
 * The admin can refuse a SUBMITTED training: it goes back to DRAFT with a reason.
 * Editing an APPROVED or PUBLISHED training sends it back to SUBMITTED: the admin reads the new text.
 */
public enum TrainingStatus {
	DRAFT, SUBMITTED, APPROVED, PUBLISHED, ARCHIVED
}
