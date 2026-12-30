package tn.bureauemploi.jobservice.web;

import java.util.List;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.bureauemploi.jobservice.dto.JobMatchResponse;
import tn.bureauemploi.jobservice.dto.JobOfferHistoryResponse;
import tn.bureauemploi.jobservice.dto.JobOfferRequest;
import tn.bureauemploi.jobservice.dto.JobOfferResponse;
import tn.bureauemploi.jobservice.dto.JobOfferSummary;
import tn.bureauemploi.jobservice.dto.RejectionRequest;
import tn.bureauemploi.jobservice.mapper.JobMapper;
import tn.bureauemploi.jobservice.service.JobService;
import tn.bureauemploi.jobservice.service.SkillMatchService;

@RestController
@RequestMapping("/api/jobs")
public class JobController {
	private final JobService jobService;
	private final JobMapper mapper;
	private final SkillMatchService skillMatchService;

	public JobController(JobService jobService, JobMapper mapper, SkillMatchService skillMatchService) {
		this.skillMatchService = skillMatchService;
		this.jobService = jobService;
		this.mapper = mapper;
	}

	@PostMapping
	@PreAuthorize("hasRole('RECRUTEUR')")
	public JobOfferResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody JobOfferRequest request) {
		return mapper.toJobOffer(jobService.createJob(UUID.fromString(jwt.getSubject()), request));
	}

	@GetMapping
	public List<JobOfferResponse> search(
			@RequestParam(required = false) String title,
			@RequestParam(required = false) String location,
			@RequestParam(required = false) UUID categoryId) {
		return jobService.search(title, location, categoryId).stream().map(mapper::toJobOffer).toList();
	}

	@GetMapping("/mine")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public List<JobOfferResponse> mine(@AuthenticationPrincipal Jwt jwt) {
		return jobService.myOffers(UUID.fromString(jwt.getSubject())).stream().map(mapper::toJobOffer).toList();
	}

	@GetMapping("/pending")
	@PreAuthorize("hasRole('ADMIN')")
	public List<JobOfferResponse> pending() {
		return jobService.pendingOffers().stream().map(mapper::toJobOffer).toList();
	}

	/** Any logged-in user: title, company and owner of these offers (used by application-service and the frontend). */
	@GetMapping("/summaries")
	@PreAuthorize("isAuthenticated()")
	public List<JobOfferSummary> summaries(@RequestParam List<UUID> ids) {
		return jobService.summaries(ids).stream().map(mapper::toSummary).toList();
	}

	/** CANDIDAT: for each open offer, which required skills are in my dossier (MS1) and which are missing. */
	@GetMapping("/matches")
	@PreAuthorize("hasRole('CANDIDAT')")
	public List<JobMatchResponse> matches() {
		return skillMatchService.matches();
	}

	@GetMapping("/{id}")
	public JobOfferResponse get(@PathVariable UUID id) {
		return mapper.toJobOffer(jobService.getPublished(id));
	}

	@PatchMapping("/{id}")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public JobOfferResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody JobOfferRequest request) {
		return mapper.toJobOffer(jobService.updateJob(UUID.fromString(jwt.getSubject()), id, request));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		jobService.deleteDraft(UUID.fromString(jwt.getSubject()), id);
	}

	@PostMapping("/{id}/submit")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public JobOfferResponse submit(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return mapper.toJobOffer(jobService.submit(UUID.fromString(jwt.getSubject()), id));
	}

	@PostMapping("/{id}/approve")
	@PreAuthorize("hasRole('ADMIN')")
	public JobOfferResponse approve(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return mapper.toJobOffer(jobService.approve(UUID.fromString(jwt.getSubject()), id));
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize("hasRole('ADMIN')")
	public JobOfferResponse reject(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody RejectionRequest request) {
		return mapper.toJobOffer(jobService.reject(UUID.fromString(jwt.getSubject()), id, request.reason()));
	}

	@PostMapping("/{id}/publish")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public JobOfferResponse publish(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return mapper.toJobOffer(jobService.publish(UUID.fromString(jwt.getSubject()), id));
	}

	@PostMapping("/{id}/close")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public JobOfferResponse close(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return mapper.toJobOffer(jobService.close(UUID.fromString(jwt.getSubject()), id));
	}

	@GetMapping("/{id}/history")
	@PreAuthorize("hasAnyRole('RECRUTEUR','ADMIN')")
	public List<JobOfferHistoryResponse> history(@AuthenticationPrincipal Jwt jwt, Authentication authentication,
			@PathVariable UUID id) {
		boolean administrator = authentication.getAuthorities().stream()
				.anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
		return jobService.history(UUID.fromString(jwt.getSubject()), id, administrator).stream()
				.map(mapper::toHistory).toList();
	}
}
