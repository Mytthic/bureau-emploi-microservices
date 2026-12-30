package tn.bureauemploi.jobservice.dto;

import java.util.UUID;

import tn.bureauemploi.jobservice.entity.VerificationStatus;

public record RecruiterResponse(
	UUID id,
	UUID keycloakUserId,
	String firstName,
	String lastName,
	String companyName,
	String registrationNumber,
	String companySector,
	String address,
	VerificationStatus verificationStatus,
	String rejectionReason
) {
}
