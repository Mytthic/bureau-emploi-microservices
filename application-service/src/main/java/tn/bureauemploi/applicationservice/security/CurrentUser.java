package tn.bureauemploi.applicationservice.security;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

import tn.bureauemploi.applicationservice.exception.ForbiddenOperationException;

/** Small helpers to read the logged-in user from the Keycloak token. */
public final class CurrentUser {

	private CurrentUser() {
	}

	/** The Keycloak user id ("sub" claim), e.g. 3f2a...-....: used as candidateId. */
	public static UUID id(Jwt jwt) {
		try {
			return UUID.fromString(jwt.getSubject());
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new ForbiddenOperationException("The token does not contain a valid user id");
		}
	}

	/** Keycloak username, e.g. "ahmed" (claim preferred_username). */
	public static String username(Jwt jwt) {
		return jwt.getClaimAsString("preferred_username");
	}

	/** "Ahmed Candidat" (claims given_name + family_name), or the username when there is no name. */
	public static String fullName(Jwt jwt) {
		String given = jwt.getClaimAsString("given_name");
		String family = jwt.getClaimAsString("family_name");
		String name = ((given == null ? "" : given) + " " + (family == null ? "" : family)).trim();
		return name.isEmpty() ? username(jwt) : name;
	}

	/** hasRole(auth, "ADMIN") checks for ROLE_ADMIN. */
	public static boolean hasRole(Authentication authentication, String role) {
		String wanted = "ROLE_" + role;
		return authentication.getAuthorities().stream().anyMatch(a -> wanted.equals(a.getAuthority()));
	}
}
