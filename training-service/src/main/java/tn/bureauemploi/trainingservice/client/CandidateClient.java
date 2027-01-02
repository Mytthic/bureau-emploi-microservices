package tn.bureauemploi.trainingservice.client;

import java.util.Map;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** OpenFeign client of MS1. "candidate-service" is its name in Eureka: no URL, no port. */
@FeignClient(name = "candidate-service")
@CircuitBreaker(name = "candidate-service")
public interface CandidateClient {

	/** Profile of the owner of the token. 404 if they have not created one. */
	@GetMapping("/api/candidates/me")
	Map<String, Object> myProfile();
}
