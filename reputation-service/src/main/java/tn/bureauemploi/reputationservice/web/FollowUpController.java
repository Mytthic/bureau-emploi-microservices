package tn.bureauemploi.reputationservice.web;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.bureauemploi.reputationservice.dto.FollowUpRequest;
import tn.bureauemploi.reputationservice.dto.FollowUpResponse;
import tn.bureauemploi.reputationservice.dto.MyFollowUpResponse;
import tn.bureauemploi.reputationservice.dto.NotesRequest;
import tn.bureauemploi.reputationservice.enums.FollowUpStatus;
import tn.bureauemploi.reputationservice.security.CurrentUser;
import tn.bureauemploi.reputationservice.service.FollowUpService;

/**
 * Follow-ups after hiring.  Gateway: http://localhost:8080/api/follow-ups
 * (The spec writes /api/followups; we use /api/follow-ups, the prefix routed by the gateway.)
 *
 *   POST /api/follow-ups                     AGENT_MEDIATION   open a follow-up (PENDING_CONFIRMATION)
 *   GET  /api/follow-ups?status=ACTIVE       AGENT_MEDIATION, ADMIN
 *   GET  /api/follow-ups/{id}                AGENT_MEDIATION, ADMIN
 *   GET  /api/follow-ups/me                  CANDIDAT          my follow-ups (without the notes of the agents)
 *   POST /api/follow-ups/{id}/confirm-hire   AGENT_MEDIATION   real hire checked -> ACTIVE
 *   POST /api/follow-ups/{id}/not-started    AGENT_MEDIATION   the person never started -> CLOSED
 *   POST /api/follow-ups/{id}/close          AGENT_MEDIATION   -> CLOSED
 */
@RestController
@RequestMapping("/api/follow-ups")
public class FollowUpController {

	private final FollowUpService service;

	public FollowUpController(FollowUpService service) {
		this.service = service;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public FollowUpResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody FollowUpRequest body) {
		return service.create(CurrentUser.id(jwt), body);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public List<FollowUpResponse> findAll(@RequestParam(required = false) FollowUpStatus status) {
		return service.findAll(status);
	}

	@GetMapping("/me")
	@PreAuthorize("hasRole('CANDIDAT')")
	public List<MyFollowUpResponse> mine(@AuthenticationPrincipal Jwt jwt) {
		return service.mine(CurrentUser.id(jwt));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public FollowUpResponse findById(@PathVariable UUID id) {
		return service.findById(id);
	}

	@PostMapping("/{id}/confirm-hire")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public FollowUpResponse confirmHire(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody(required = false) NotesRequest body) {   // the body is optional
		return service.confirmHire(CurrentUser.id(jwt), id, body);
	}

	@PostMapping("/{id}/not-started")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public FollowUpResponse notStarted(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody(required = false) NotesRequest body) {
		return service.notStarted(CurrentUser.id(jwt), id, body);
	}

	@PostMapping("/{id}/close")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public FollowUpResponse close(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody(required = false) NotesRequest body) {
		return service.close(CurrentUser.id(jwt), id, body);
	}
}
