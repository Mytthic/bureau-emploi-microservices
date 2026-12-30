package tn.bureauemploi.applicationservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security of the microservice.
 *
 * The gateway already checked the token, but the service checks it again
 * ("defense in depth"): someone could call the service directly on its port.
 * The token arrives in the header "Authorization: Bearer ..." forwarded by the gateway.
 */
@Configuration
@EnableMethodSecurity   // allows @PreAuthorize("hasRole('ADMIN')") on controller methods
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.csrf(csrf -> csrf.disable())   // REST API with tokens, no cookies
			.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
				// Swagger UI and the OpenAPI description are public (the API calls themselves still need a token)
				.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
				.anyRequest().authenticated()
			)
			.oauth2ResourceServer(oauth2 -> oauth2
				.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakJwtConverter())));
		return http.build();
	}

	/** Uses the Keycloak roles and the Keycloak username ("ahmed"). */
	private JwtAuthenticationConverter keycloakJwtConverter() {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
		converter.setPrincipalClaimName("preferred_username");
		return converter;
	}
}
