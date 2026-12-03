package tn.bureauemploi.discoveryserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Discovery Server (Eureka).
 *
 * Every microservice (candidate, job, application, ...) registers here with
 * its name and address. Other services and the API Gateway then ask Eureka
 * "where is job-service?" instead of using hard-coded URLs.
 * This is called "service discovery".
 */
@SpringBootApplication
@EnableEurekaServer   // turns this Spring Boot app into a Eureka registry
public class DiscoveryServerApplication {

	public static void main(String[] args) {
		SpringApplication.run(DiscoveryServerApplication.class, args);
	}
}
