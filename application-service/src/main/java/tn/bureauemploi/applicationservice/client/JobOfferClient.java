package tn.bureauemploi.applicationservice.client;

import java.util.Set;
import java.util.UUID;

/**
 * What MS3 needs to know from MS2 (job-service) about a job offer.
 *
 * RemoteJobOfferClient asks job-service with OpenFeign (ms3.job-service.mode = remote, see config-repo).
 * StaticJobOfferClient gives fixed answers: used by the tests, which run without job-service.
 */
public interface JobOfferClient {

	/** Is the offer PUBLISHED, so that candidates can apply? */
	boolean isOpenForApplications(UUID jobOfferId);

	/** Does this job offer belong to this recruiter (Keycloak id)? */
	boolean isOwnedBy(UUID jobOfferId, String recruiterKeycloakId);

	/** Which of these offers belong to this recruiter? One question for a whole list. */
	Set<UUID> ownedAmong(Set<UUID> jobOfferIds, String recruiterKeycloakId);
}
