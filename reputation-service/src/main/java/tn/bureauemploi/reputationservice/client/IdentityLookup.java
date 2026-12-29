package tn.bureauemploi.reputationservice.client;

import java.util.UUID;

/**
 * Answers "which Candidate (MS1) is this logged-in user?".
 *
 * The team chose ONE id for a person in all the services: the Keycloak id ("sub" in the token).
 * MS3, MS4 and MS5 store it as candidateId, and MS1 knows it (keycloakUserId). So no call to MS1
 * is needed to check that Ahmed disputes a recommendation about HIMSELF (see LocalIdentityLookup).
 * MS1 is only asked if a candidate exists (CandidateDirectory), and by the front for the names.
 */
public interface IdentityLookup {

	UUID candidateIdOf(UUID keycloakUserId);
}
