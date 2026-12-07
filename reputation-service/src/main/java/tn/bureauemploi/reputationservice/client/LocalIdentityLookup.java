package tn.bureauemploi.reputationservice.client;

import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Standalone mode (before integration with MS1):
 * we use the candidate's Keycloak id as his candidateId.
 * In Postman, recommendations about ahmed use ahmed's Keycloak id ({{sub_ahmed}}).
 */
@Component
public class LocalIdentityLookup implements IdentityLookup {

	@Override
	public UUID candidateIdOf(UUID keycloakUserId) {
		return keycloakUserId;
	}
}
