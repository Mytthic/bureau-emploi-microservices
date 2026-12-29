package tn.bureauemploi.jobservice.dto;

import java.util.UUID;

/**
 * What everybody may know about a verified company: enough to show its name or choose it in a list.
 * recruiterId = the Keycloak id of its recruiter, the id that the other services store.
 */
public record CompanyResponse(
	UUID recruiterId,
	String companyName,
	String companySector
) {
}
