package tn.bureauemploi.reputationservice.client;

import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * The candidateId of a user IS their Keycloak id: the rule shared by MS3, MS4 and MS5.
 * In Postman, recommendations about ahmed use ahmed's Keycloak id ({{sub_ahmed}}).
 */
@Component
public class LocalIdentityLookup implements IdentityLookup {

	@Override
	public UUID candidateIdOf(UUID keycloakUserId) {
		return keycloakUserId;
	}
}
