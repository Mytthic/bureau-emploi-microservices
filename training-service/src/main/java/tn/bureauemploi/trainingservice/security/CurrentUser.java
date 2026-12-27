package tn.bureauemploi.trainingservice.security;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Who is calling, read from the Keycloak token.
 * id = the claim "sub", the unique Keycloak id: this is what we store in our tables.
 */
public record CurrentUser(UUID id, String fullName, boolean admin) {

	/** A visitor without token (public catalogue): owns nothing, is not an admin. */
	private static final CurrentUser VISITOR = new CurrentUser(null, "visitor", false);

	public static CurrentUser of(Authentication auth) {
		if (!(auth instanceof JwtAuthenticationToken token)) {
			return VISITOR;
		}
		Jwt jwt = token.getToken();
		boolean admin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
		return new CurrentUser(UUID.fromString(jwt.getSubject()), displayName(jwt), admin);
	}

	private static String displayName(Jwt jwt) {
		String name = jwt.getClaimAsString("name");
		if (name == null || name.isBlank()) {
			name = jwt.getClaimAsString("preferred_username");
		}
		if (name == null || name.isBlank()) {
			name = jwt.getSubject();
		}
		return name.length() > 200 ? name.substring(0, 200) : name;
	}
}
