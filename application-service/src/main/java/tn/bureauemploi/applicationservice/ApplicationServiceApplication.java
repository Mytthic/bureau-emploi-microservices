package tn.bureauemploi.applicationservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * MS3 - Application Service.
 *
 * Manages the job applications (a candidate applies to a job offer)
 * and the interviews planned by recruiters.
 *
 * Port 8083, database application_db (see config-repo/application-service.yml).
 * Reached through the gateway on /api/applications/** and /api/interviews/**.
 */
@SpringBootApplication
public class ApplicationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApplicationServiceApplication.class, args);
	}
}
