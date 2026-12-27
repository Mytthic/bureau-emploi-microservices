package tn.bureauemploi.applicationservice.mapper;

import tn.bureauemploi.applicationservice.dto.ApplicationHistoryResponse;
import tn.bureauemploi.applicationservice.dto.ApplicationResponse;
import tn.bureauemploi.applicationservice.entity.Application;
import tn.bureauemploi.applicationservice.entity.ApplicationHistory;

/** Converts entities (database) into DTOs (JSON returned by the API). */
public final class ApplicationMapper {

	private ApplicationMapper() {
	}

	public static ApplicationResponse toResponse(Application a) {
		return new ApplicationResponse(
				a.getId(), a.getCandidateId(), a.getCandidateUsername(), a.getCandidateName(),
				a.getJobOfferId(), a.getCvId(), a.getCvFileName(),
				a.getSubmittedCvRef(), a.getCoverLetter(), a.getStatus(), a.getAppliedAt(),
				a.isWarned(), a.getWarningReason(), a.getWarnedAt());
	}

	public static ApplicationHistoryResponse toResponse(ApplicationHistory h) {
		return new ApplicationHistoryResponse(
				h.getId(), h.getOldStatus(), h.getNewStatus(),
				h.getChangedBy(), h.getChangedAt(), h.getComment());
	}
}
