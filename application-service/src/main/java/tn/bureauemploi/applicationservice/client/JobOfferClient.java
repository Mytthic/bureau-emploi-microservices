package tn.bureauemploi.applicationservice.client;

import java.util.UUID;

/**
 * What MS3 needs to know from MS2 (job-service) about a job offer.
 *
 * Today: StaticJobOfferClient (fixed answers, because MS2 is not written yet).
 * Later: an OpenFeign implementation that calls job-service through Eureka.
 * The rest of the code only uses this interface, so nothing else will change.
 */
public interface JobOfferClient {

	/** Is the offer PUBLISHED, so that candidates can apply? */
	boolean isOpenForApplications(UUID jobOfferId);

	/** Does this job offer belong to this recruiter (Keycloak id)? */
	boolean isOwnedBy(UUID jobOfferId, String recruiterKeycloakId);
}
