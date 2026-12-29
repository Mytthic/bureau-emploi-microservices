package tn.bureauemploi.trainingservice.dto;

import java.time.LocalDate;
import java.util.UUID;

public record CertificateResponse(
		UUID id,
		UUID enrollmentId,
		String certificateNumber,
		LocalDate issueDate,
		String documentRef,
		String verificationCode,
		String trainingTitle,
		String candidateName) {
}
