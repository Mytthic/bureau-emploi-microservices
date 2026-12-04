package tn.bureauemploi.applicationservice.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.bureauemploi.applicationservice.dto.ApplicationHistoryResponse;
import tn.bureauemploi.applicationservice.dto.ApplicationResponse;
import tn.bureauemploi.applicationservice.dto.CreateApplicationRequest;
import tn.bureauemploi.applicationservice.dto.WithdrawRequest;
import tn.bureauemploi.applicationservice.security.CurrentUser;
import tn.bureauemploi.applicationservice.service.ApplicationService;

/**
 * REST API of the applications (MS3 document, section 9).
 * Through the gateway: http://localhost:8080/api/applications/...
 * Every endpoint needs a Keycloak token; @PreAuthorize checks the role.
 */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

	private final ApplicationService applicationService;

	public ApplicationController(ApplicationService applicationService) {
		this.applicationService = applicationService;
	}

	/** POST /api/applications : submit an application (CANDIDAT). 201 Created. */
	@PostMapping
	@PreAuthorize("hasRole('CANDIDAT')")
	public ResponseEntity<ApplicationResponse> submit(@Valid @RequestBody CreateApplicationRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		ApplicationResponse created = applicationService.submit(CurrentUser.id(jwt), request);
		return ResponseEntity.created(URI.create("/api/applications/" + created.id())).body(created);
	}

	/** GET /api/applications/me : my applications (CANDIDAT). */
	@GetMapping("/me")
	@PreAuthorize("hasRole('CANDIDAT')")
	public List<ApplicationResponse> myApplications(@AuthenticationPrincipal Jwt jwt) {
		return applicationService.findMine(CurrentUser.id(jwt));
	}

	/** POST /api/applications/{id}/withdraw : withdraw my application (CANDIDAT). Body optional: {"reason": "..."} */
	@PostMapping("/{id}/withdraw")
	@PreAuthorize("hasRole('CANDIDAT')")
	public ApplicationResponse withdraw(@PathVariable UUID id,
			@Valid @RequestBody(required = false) WithdrawRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		String reason = request == null ? null : request.reason();
		return applicationService.withdraw(id, CurrentUser.id(jwt), reason);
	}

	/** GET /api/applications/{id}/history : status history (owner CANDIDAT or ADMIN). */
	@GetMapping("/{id}/history")
	@PreAuthorize("hasAnyRole('CANDIDAT', 'ADMIN')")
	public List<ApplicationHistoryResponse> history(@PathVariable UUID id,
			@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
		return applicationService.history(id, CurrentUser.id(jwt), CurrentUser.hasRole(authentication, "ADMIN"));
	}
}
