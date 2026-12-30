package tn.bureauemploi.jobservice.web;

import java.util.UUID;
import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.bureauemploi.jobservice.dto.CompanyResponse;
import tn.bureauemploi.jobservice.dto.RecruiterRequest;
import tn.bureauemploi.jobservice.dto.RejectionRequest;
import tn.bureauemploi.jobservice.dto.RecruiterResponse;
import tn.bureauemploi.jobservice.mapper.JobMapper;
import tn.bureauemploi.jobservice.service.JobService;

@RestController
@RequestMapping("/api/recruiters")
public class RecruiterController {
	private final JobService jobService;
	private final JobMapper mapper;

	public RecruiterController(JobService jobService, JobMapper mapper) {
		this.jobService = jobService;
		this.mapper = mapper;
	}

	@PostMapping("/me")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public RecruiterResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RecruiterRequest request) {
		return mapper.toRecruiter(jobService.createOrUpdateRecruiter(UUID.fromString(jwt.getSubject()), request));
	}

	@GetMapping("/me")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public RecruiterResponse get(@AuthenticationPrincipal Jwt jwt) {
		return mapper.toRecruiter(jobService.getRecruiter(UUID.fromString(jwt.getSubject())));
	}

	@PatchMapping("/me")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public RecruiterResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RecruiterRequest request) {
		return mapper.toRecruiter(jobService.createOrUpdateRecruiter(UUID.fromString(jwt.getSubject()), request));
	}

	@PostMapping("/{id}/verify")
	@PreAuthorize("hasRole('ADMIN')")
	public RecruiterResponse verify(@PathVariable UUID id) {
		return mapper.toRecruiter(jobService.verifyRecruiter(id));
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize("hasRole('ADMIN')")
	public RecruiterResponse reject(@PathVariable UUID id, @Valid @RequestBody RejectionRequest request) {
		return mapper.toRecruiter(jobService.rejectRecruiter(id, request.reason()));
	}

	@GetMapping("/pending")
	@PreAuthorize("hasRole('ADMIN')")
	public List<RecruiterResponse> pending() {
		return jobService.pendingRecruiters().stream().map(mapper::toRecruiter).toList();
	}

	/** Public (see SecurityConfig): the verified companies, to show or choose a company by its name. */
	@GetMapping("/companies")
	public List<CompanyResponse> companies() {
		return jobService.verifiedCompanies().stream().map(mapper::toCompany).toList();
	}
}
