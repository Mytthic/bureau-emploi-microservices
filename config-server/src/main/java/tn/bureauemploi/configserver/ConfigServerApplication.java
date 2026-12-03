package tn.bureauemploi.configserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

/**
 * Config Server (centralized configuration).
 *
 * Instead of each microservice keeping its own settings (ports, database,
 * RabbitMQ, Keycloak...), all the settings live in ONE place: the config-repo
 * folder. When a service starts, it asks this server for its configuration:
 *   GET http://localhost:8888/{service-name}/{profile}
 *   e.g. http://localhost:8888/candidate-service/default
 */
@SpringBootApplication
@EnableConfigServer   // turns this Spring Boot app into a configuration server
public class ConfigServerApplication {

	public static void main(String[] args) {
		SpringApplication.run(ConfigServerApplication.class, args);
	}
}
