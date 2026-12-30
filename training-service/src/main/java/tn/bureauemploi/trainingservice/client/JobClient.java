package tn.bureauemploi.trainingservice.client;

import java.util.List;
import java.util.UUID;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** OpenFeign client of MS2. "job-service" is its name in Eureka: no URL, no port. */
@FeignClient(name = "job-service")
public interface JobClient {

	/** One open offer: its required skills that the candidate has, and those that are missing. */
	record JobMatch(UUID jobId, List<String> matched, List<String> missing) {
	}

	/** For the owner of the token. Empty if they have no dossier. */
	@GetMapping("/api/jobs/matches")
	List<JobMatch> matches();
}
