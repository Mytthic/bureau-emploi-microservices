package tn.bureauemploi.applicationservice.client;

import java.util.List;
import java.util.UUID;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** OpenFeign client of MS2. "job-service" is its name in Eureka: no URL, no port. */
@FeignClient(name = "job-service")
@CircuitBreaker(name = "job-service")
public interface JobServiceApi {

	/** Unknown offers, drafts and offers being reviewed are simply missing from the answer. */
	@GetMapping("/api/jobs/summaries")
	List<JobOfferSummary> summaries(@RequestParam("ids") List<UUID> ids);

	/** recruiterId = the Keycloak id of the recruiter; open = candidates can apply today. */
	record JobOfferSummary(UUID id, String title, String companyName, UUID recruiterId, boolean open) {
	}
}
