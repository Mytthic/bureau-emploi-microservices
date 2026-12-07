package tn.bureauemploi.reputationservice.web;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
import tn.bureauemploi.reputationservice.dto.ActionRequest;
import tn.bureauemploi.reputationservice.dto.ActionResponse;
import tn.bureauemploi.reputationservice.dto.ComplaintResponse;
import tn.bureauemploi.reputationservice.dto.EscalateRequest;
import tn.bureauemploi.reputationservice.dto.ResolveRequest;
import tn.bureauemploi.reputationservice.enums.ComplaintStatus;
import tn.bureauemploi.reputationservice.security.CurrentUser;
import tn.bureauemploi.reputationservice.service.ComplaintService;

/**
 * Official complaints and mediation.  Gateway: http://localhost:8080/api/complaints
 * Confidential: AGENT_MEDIATION (only her own complaints) and ADMIN (audit, read only).
 *
 *   GET  /api/complaints?status=IN_MEDIATION    my complaints (agent) / all (admin)
 *   GET  /api/complaints/{id}                   one complaint
 *   GET  /api/complaints/{id}/actions           the mediation log
 *   POST /api/complaints/{id}/actions           AGENT_MEDIATION   log an intervention
 *   POST /api/complaints/{id}/resolve           AGENT_MEDIATION   document the resolution
 *   POST /api/complaints/{id}/escalate          AGENT_MEDIATION   send to a competent authority
 */
@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

	private final ComplaintService service;

	public ComplaintController(ComplaintService service) {
		this.service = service;
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public List<ComplaintResponse> findAll(@AuthenticationPrincipal Jwt jwt, Authentication auth,
			@RequestParam(required = false) ComplaintStatus status) {
		return service.findAll(CurrentUser.id(jwt), CurrentUser.isAdmin(auth), status);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public ComplaintResponse findById(@AuthenticationPrincipal Jwt jwt, Authentication auth, @PathVariable UUID id) {
		return service.findById(CurrentUser.id(jwt), CurrentUser.isAdmin(auth), id);
	}

	@GetMapping("/{id}/actions")
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public List<ActionResponse> actions(@AuthenticationPrincipal Jwt jwt, Authentication auth, @PathVariable UUID id) {
		return service.actions(CurrentUser.id(jwt), CurrentUser.isAdmin(auth), id);
	}

	@PostMapping("/{id}/actions")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public ActionResponse addAction(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody ActionRequest body) {
		return service.addAction(CurrentUser.id(jwt), id, body);
	}

	@PostMapping("/{id}/resolve")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public ComplaintResponse resolve(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody ResolveRequest body) {
		return service.resolve(CurrentUser.id(jwt), id, body);
	}

	@PostMapping("/{id}/escalate")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public ComplaintResponse escalate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody EscalateRequest body) {
		return service.escalate(CurrentUser.id(jwt), id, body);
	}
}
