package tn.bureauemploi.reputationservice.client;

import java.util.List;
import java.util.UUID;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** OpenFeign client of MS2. "job-service" is its name in Eureka: no URL, no port. */
@FeignClient(name = "job-service")
@CircuitBreaker(name = "job-service")
public interface CompanyClient {

	/** The companies verified by the admin. */
	@GetMapping("/api/recruiters/companies")
	List<Company> companies();

	/** recruiterId = the Keycloak id of the recruiter, the same id that MS5 stores. */
	record Company(UUID recruiterId, String companyName, String companySector) {
	}
}
