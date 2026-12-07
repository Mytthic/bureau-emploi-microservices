package tn.bureauemploi.reputationservice.security;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Small helper to read who is calling, from the Keycloak token.
 * "sub" (subject) = the unique Keycloak id of the user, a UUID.
 * We store it in our tables (keycloakUserId, authorKeycloakId...) instead of a username.
 */
public final class CurrentUser {

	private CurrentUser() {
	}

	public static UUID id(Jwt jwt) {
		String sub = jwt.getSubject();
		if (sub == null) {
			throw new IllegalStateException("The token has no 'sub' claim (check the Keycloak client scopes)");
		}
		return UUID.fromString(sub);
	}

	/** True if the caller has the Keycloak role ADMIN (Spring role ROLE_ADMIN). */
	public static boolean isAdmin(Authentication auth) {
		return auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
	}
}
