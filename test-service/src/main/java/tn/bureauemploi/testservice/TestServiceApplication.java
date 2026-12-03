package tn.bureauemploi.testservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Test service: a tiny microservice that proves the whole chain works:
 *   Keycloak (token) -> API Gateway (8080) -> Eureka (finds the service) -> this service.
 *
 * It is also the TEMPLATE for the 5 real microservices: copy this project,
 * rename it (e.g. candidate-service), add your entities and controllers.
 */
@SpringBootApplication
public class TestServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(TestServiceApplication.class, args);
	}
}
