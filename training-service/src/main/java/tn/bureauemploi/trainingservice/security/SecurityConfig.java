package tn.bureauemploi.trainingservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security of the microservice.
 * The gateway already checked the token, but the service checks it again
 * ("defense in depth"): someone could call the service directly on its port.
 * The role needed by each endpoint is written on the controllers (@PreAuthorize).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.csrf(csrf -> csrf.disable())   // REST API with tokens, no cookies
			.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
				// API documentation, only on the service port 8084 (not through the gateway)
				.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
				// Private lists that live under /api/trainings: must be BEFORE the public rule
				.requestMatchers("/api/trainings/mine", "/api/trainings/all", "/api/trainings/recommended").authenticated()
				// Public catalogue (same rule as in the gateway)
				.requestMatchers(HttpMethod.GET, "/api/trainings", "/api/trainings/**").permitAll()
				// An employer without an account can check a certificate (same rule as in the gateway)
				.requestMatchers(HttpMethod.GET, "/api/certificates/verify/**").permitAll()
				.anyRequest().authenticated()
			)
			.oauth2ResourceServer(oauth2 -> oauth2
				.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakJwtConverter())));
		return http.build();
	}

	/** Uses the Keycloak roles and the Keycloak username ("mohamed"). */
	private JwtAuthenticationConverter keycloakJwtConverter() {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
		converter.setPrincipalClaimName("preferred_username");
		return converter;
	}
}
