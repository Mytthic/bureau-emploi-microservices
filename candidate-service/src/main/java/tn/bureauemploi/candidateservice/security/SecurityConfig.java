package tn.bureauemploi.candidateservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Le service revalide lui-même le JWT Keycloak (la passerelle ne suffit pas).
 * Le décodeur JWT est configuré par Spring Boot à partir de
 * spring.security.oauth2.resourceserver.jwt.issuer-uri (config-repo/application.yml).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                // catalogue de compétences public (même règle que la passerelle)
                .requestMatchers(HttpMethod.GET, "/api/skills", "/api/skills/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/skills").hasRole("ADMIN")
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // appels inter-services directs (non routés par la passerelle)
                .requestMatchers("/api/internal/**").hasAnyRole("SERVICE", "ADMIN")
                // espace du candidat
                .requestMatchers("/api/candidates/me", "/api/candidates/me/**").hasRole("CANDIDAT")
                // noms des candidats (nom et ville seulement), utilisés par MS5 et par le front
                .requestMatchers(HttpMethod.GET, "/api/candidates/names").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/candidates/search").hasAnyRole("CANDIDAT", "RECRUTEUR", "AGENT_MEDIATION", "ADMIN")
                // consultation limitée par un tiers autorisé
                .requestMatchers(HttpMethod.GET, "/api/candidates", "/api/candidates/**").hasAnyRole("RECRUTEUR", "AGENT_MEDIATION", "ADMIN")
                .anyRequest().denyAll())
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
        converter.setPrincipalClaimName("preferred_username");
        return converter;
    }
}
