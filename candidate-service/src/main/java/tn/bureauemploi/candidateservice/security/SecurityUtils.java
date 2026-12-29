package tn.bureauemploi.candidateservice.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public final class SecurityUtils {
    private SecurityUtils() {}

    /** Le claim "sub" du JWT Keycloak = keycloakUserId. */
    public static UUID currentUserId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
