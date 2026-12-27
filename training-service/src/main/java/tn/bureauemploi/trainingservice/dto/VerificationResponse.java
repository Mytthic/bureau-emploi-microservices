package tn.bureauemploi.trainingservice.dto;

import java.time.LocalDate;

/** Only what is printed on the certificate: no internal id, no Keycloak id. */
public record VerificationResponse(
		boolean valid,
		String certificateNumber,
		LocalDate issueDate,
		String candidateName,
		String trainingTitle,
		int durationHours) {
}
