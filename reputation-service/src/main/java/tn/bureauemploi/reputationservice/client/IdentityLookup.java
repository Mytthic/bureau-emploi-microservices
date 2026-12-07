package tn.bureauemploi.reputationservice.client;

import java.util.UUID;

/**
 * Answers "which Candidate (MS1) is this logged-in user?".
 *
 * In MS1, a Candidate has its own id AND a keycloakUserId. Our recommendations store the
 * MS1 candidateId, but the token only gives us the Keycloak id ("sub"). So to check that
 * Ahmed disputes a recommendation about HIMSELF, we must translate Keycloak id -> candidateId.
 *
 * Today (MS1 not ready): LocalIdentityLookup, candidateId = Keycloak id.
 * At integration: a second implementation will call MS1 (GET /api/candidates/me) with OpenFeign.
 * The services only know this interface, so nothing else will change.
 */
public interface IdentityLookup {

	UUID candidateIdOf(UUID keycloakUserId);
}
