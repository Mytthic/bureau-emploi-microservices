package tn.bureauemploi.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway: the single entry point of the platform (http://localhost:8080).
 *
 * 1. The frontend sends every request to the gateway, with the Keycloak token
 *    in the header "Authorization: Bearer <token>".
 * 2. The gateway checks the token (SecurityConfig) and the role rules.
 * 3. It forwards the request to the right microservice, found in Eureka
 *    (routes are in config-repo/api-gateway.yml).
 */
@SpringBootApplication
public class ApiGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiGatewayApplication.class, args);
	}
}
