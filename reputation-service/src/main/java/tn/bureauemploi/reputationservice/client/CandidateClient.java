package tn.bureauemploi.reputationservice.client;

import java.util.List;
import java.util.UUID;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** OpenFeign client of MS1. "candidate-service" is its name in Eureka: no URL, no port. */
@FeignClient(name = "candidate-service")
@CircuitBreaker(name = "candidate-service")
public interface CandidateClient {

	/** The names of these candidates. A person who has no candidate profile is not in the answer. */
	@GetMapping("/api/candidates/names")
	List<CandidateName> names(@RequestParam("ids") UUID candidateId);

	/** userId = the Keycloak id of the candidate, the same id that MS5 stores. */
	record CandidateName(UUID userId, String fullName, String city) {
	}
}
