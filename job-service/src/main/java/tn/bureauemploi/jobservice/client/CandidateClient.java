package tn.bureauemploi.jobservice.client;

import java.util.List;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** OpenFeign client of MS1. "candidate-service" is its name in Eureka: no URL, no port. */
@FeignClient(name = "candidate-service")
@CircuitBreaker(name = "candidate-service")
public interface CandidateClient {

	/** The skills of the candidate who is logged in (their token is forwarded). 404 = no dossier yet. */
	@GetMapping("/api/candidates/me/skills")
	List<CandidateSkill> mySkills();

	record CandidateSkill(Skill skill) {
	}

	record Skill(String name) {
	}
}
