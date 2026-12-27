package tn.bureauemploi.trainingservice.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import tn.bureauemploi.trainingservice.dto.CertificateResponse;
import tn.bureauemploi.trainingservice.dto.EnrollmentResponse;
import tn.bureauemploi.trainingservice.dto.ProgressRequest;
import tn.bureauemploi.trainingservice.dto.ResultRequest;
import tn.bureauemploi.trainingservice.security.CurrentUser;
import tn.bureauemploi.trainingservice.service.CertificateService;
import tn.bureauemploi.trainingservice.service.EnrollmentService;

@RestController
@RequestMapping("/api/enrollments")
@Tag(name = "4. Enrollments")
public class EnrollmentController {

	private final EnrollmentService service;
	private final CertificateService certificateService;

	public EnrollmentController(EnrollmentService service, CertificateService certificateService) {
		this.service = service;
		this.certificateService = certificateService;
	}

	@Operation(summary = "CANDIDAT: my enrollments")
	@PreAuthorize("hasRole('CANDIDAT')")
	@GetMapping("/me")
	public List<EnrollmentResponse> mine(Authentication auth) {
		return service.findMine(CurrentUser.of(auth).id());
	}

	@Operation(summary = "CANDIDAT: cancel, before the session starts")
	@PreAuthorize("hasRole('CANDIDAT')")
	@PostMapping("/{id}/cancel")
	public EnrollmentResponse cancel(@PathVariable UUID id, Authentication auth) {
		return service.cancel(id, CurrentUser.of(auth));
	}

	@Operation(summary = "FORMATEUR: update the progress (0 to 100)")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PatchMapping("/{id}/progress")
	public EnrollmentResponse progress(@PathVariable UUID id, Authentication auth,
			@Valid @RequestBody ProgressRequest body) {
		return service.updateProgress(id, CurrentUser.of(auth), body.progressPercentage());
	}

	@Operation(summary = "FORMATEUR: record the final result (PASSED or FAILED)")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PatchMapping("/{id}/result")
	public EnrollmentResponse result(@PathVariable UUID id, Authentication auth,
			@Valid @RequestBody ResultRequest body) {
		return service.recordResult(id, CurrentUser.of(auth), body.finalResult());
	}

	@Operation(summary = "FORMATEUR or ADMIN: generate the certificate, only after PASSED")
	@PreAuthorize("hasAnyRole('FORMATEUR','ADMIN')")
	@PostMapping("/{id}/certificate")
	@ResponseStatus(HttpStatus.CREATED)
	public CertificateResponse certificate(@PathVariable UUID id, Authentication auth) {
		return certificateService.issue(id, CurrentUser.of(auth));
	}
}
