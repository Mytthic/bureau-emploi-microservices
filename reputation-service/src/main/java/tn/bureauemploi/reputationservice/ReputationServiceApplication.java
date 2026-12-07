package tn.bureauemploi.reputationservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * MS5 - Reputation & Mediation Service (port 8085, database reputation_db).
 *
 * Manages company reviews, candidate recommendations, follow-ups after hiring,
 * complaint requests, official complaints and mediation actions.
 * Nadia (role AGENT_MEDIATION) is the main actor.
 *
 * Created from the test-service template: it registers in Eureka, reads its
 * config from the Config Server and checks the Keycloak token on every request.
 */
@SpringBootApplication
public class ReputationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ReputationServiceApplication.class, args);
	}
}
