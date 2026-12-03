package tn.bureauemploi.apigateway.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Reads the roles from a Keycloak token and gives them to Spring Security.
 *
 * Keycloak puts the realm roles in the token like this:
 *   "realm_access": { "roles": ["CANDIDAT", "offline_access", ...] }
 *
 * Spring Security expects roles named "ROLE_xxx", so "ADMIN" becomes
 * "ROLE_ADMIN". After that, hasRole("ADMIN") works in SecurityConfig.
 */
public class KeycloakRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

	@Override
	public Collection<GrantedAuthority> convert(Jwt jwt) {
		Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
		if (realmAccess == null || !(realmAccess.get("roles") instanceof List<?> roles)) {
			return List.of();   // no roles in the token
		}
		return roles.stream()
				.map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
				.toList();
	}
}
