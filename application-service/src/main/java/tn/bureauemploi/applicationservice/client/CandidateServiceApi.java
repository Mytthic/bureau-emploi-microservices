package tn.bureauemploi.applicationservice.client;

import java.util.UUID;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** OpenFeign client of MS1. The candidate's own token is forwarded: only their own CVs can be read. */
@FeignClient(name = "candidate-service")
@CircuitBreaker(name = "candidate-service")
public interface CandidateServiceApi {

	/** 404 if this CV is not in the dossier of the candidate. */
	@GetMapping("/api/candidates/me/cvs/{id}/download")
	ResponseEntity<byte[]> downloadMyCv(@PathVariable("id") UUID id);
}
