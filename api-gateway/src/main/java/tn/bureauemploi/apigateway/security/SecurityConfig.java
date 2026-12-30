package tn.bureauemploi.apigateway.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Security rules of the gateway.
 *
 * The gateway is a "resource server": it doesn't show a login page, it only
 * checks the JWT token sent by the frontend (header Authorization: Bearer ...).
 * The token is signed by Keycloak; Spring checks the signature using the
 * issuer-uri from config-repo/application.yml.
 *
 * The Authorization header is forwarded as-is to the microservices, so they
 * can also read the token (who is the user, which roles).
 */
@Configuration
@EnableWebFluxSecurity   // the gateway is reactive (WebFlux), so we use the WebFlux security API
public class SecurityConfig {

	@Bean
	public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
		http
			// No sessions/cookies, only tokens -> CSRF protection is not needed
			.csrf(ServerHttpSecurity.CsrfSpec::disable)
			// Use the CORS settings from api-gateway.yml (globalcors)
			.cors(Customizer.withDefaults())

			.authorizeExchange(auth -> auth
				// Browser "preflight" requests (CORS) never carry a token
				.pathMatchers(HttpMethod.OPTIONS).permitAll()
				// Health check of the gateway, and its numbers for Prometheus
				.pathMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
				// Swagger: one page with the documentation of all the services.
				// Everybody can read it, but a call still needs a token and the right role.
				.pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**", "/v3/api-docs/**").permitAll()
				.pathMatchers(HttpMethod.GET, "/docs/**").permitAll()

				// Public pages: anyone can read published jobs, job categories, training and skills
				.pathMatchers(HttpMethod.GET, "/api/jobs/**").permitAll()
				.pathMatchers(HttpMethod.GET, "/api/categories/**").permitAll()
				.pathMatchers(HttpMethod.GET, "/api/trainings/**").permitAll()
				.pathMatchers(HttpMethod.GET, "/api/skills/**").permitAll()
				// A visitor reads the reviews of a company: its name, its reviews, its average
				.pathMatchers(HttpMethod.GET, "/api/recruiters/companies").permitAll()
				.pathMatchers(HttpMethod.GET, "/api/reviews/company/**", "/api/reviews/ratings").permitAll()
				// An employer without an account can check the code printed on a certificate
				.pathMatchers(HttpMethod.GET, "/api/certificates/verify/**").permitAll()

				// Sign up: a visitor has no token yet
				.pathMatchers(HttpMethod.POST, "/api/users/register").permitAll()

				// Administration: only users with the Keycloak role ADMIN
				.pathMatchers("/api/admin/**").hasRole("ADMIN")

				// Everything else: any logged-in user (valid token)
				.anyExchange().authenticated()
			)

			// Validate JWT tokens and read the Keycloak roles with our converter
			.oauth2ResourceServer(oauth2 -> oauth2
				.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakJwtConverter())));

		return http.build();
	}

	/** Turns a Keycloak JWT into a Spring "Authentication" with ROLE_xxx authorities. */
	private ReactiveJwtAuthenticationConverterAdapter keycloakJwtConverter() {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
		// Use the Keycloak username (e.g. "ahmed") as the user's name
		converter.setPrincipalClaimName("preferred_username");
		return new ReactiveJwtAuthenticationConverterAdapter(converter);
	}
}
