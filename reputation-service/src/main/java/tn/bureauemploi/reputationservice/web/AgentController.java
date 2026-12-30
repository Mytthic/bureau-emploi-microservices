package tn.bureauemploi.reputationservice.web;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.bureauemploi.reputationservice.dto.ActiveRequest;
import tn.bureauemploi.reputationservice.dto.AgentRequest;
import tn.bureauemploi.reputationservice.dto.AgentResponse;
import tn.bureauemploi.reputationservice.dto.TransferRequest;
import tn.bureauemploi.reputationservice.security.CurrentUser;
import tn.bureauemploi.reputationservice.service.AgentService;

/**
 * Mediation agents' profiles.  Through the gateway: http://localhost:8080/api/agents
 *
 *   POST  /api/agents/me            AGENT_MEDIATION  create my profile
 *   GET   /api/agents/me            AGENT_MEDIATION  see my profile
 *   PUT   /api/agents/me            AGENT_MEDIATION  change my profile
 *   GET   /api/agents?active=true   AGENT_MEDIATION, ADMIN  list agents
 *   GET   /api/agents/{id}          AGENT_MEDIATION, ADMIN  one agent
 *   PATCH /api/agents/{id}/active   ADMIN            activate / deactivate
 *   POST  /api/agents/{id}/transfer ADMIN            give the open cases to another agent
 */
@RestController
@RequestMapping("/api/agents")
public class AgentController {

	private final AgentService service;

	public AgentController(AgentService service) {
		this.service = service;
	}

	@PostMapping("/me")
	@ResponseStatus(HttpStatus.CREATED)   // 201 Created
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public AgentResponse createMyProfile(@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody AgentRequest request) {   // @Valid checks @NotBlank... -> 400 if wrong
		return service.createMyProfile(CurrentUser.id(jwt), request);
	}

	@GetMapping("/me")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public AgentResponse myProfile(@AuthenticationPrincipal Jwt jwt) {
		return service.getMyProfile(CurrentUser.id(jwt));
	}

	@PutMapping("/me")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public AgentResponse updateMyProfile(@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody AgentRequest request) {
		return service.updateMyProfile(CurrentUser.id(jwt), request);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public List<AgentResponse> findAll(@RequestParam(required = false) Boolean active) {
		return service.findAll(active);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public AgentResponse findById(@PathVariable UUID id) {
		return service.findById(id);
	}

	@PatchMapping("/{id}/active")
	@PreAuthorize("hasRole('ADMIN')")
	public AgentResponse setActive(@PathVariable UUID id, @Valid @RequestBody ActiveRequest request) {
		return service.setActive(id, request.active());
	}

	@PostMapping("/{id}/transfer")
	@PreAuthorize("hasRole('ADMIN')")
	public AgentResponse transfer(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody TransferRequest request) {
		return service.transfer(CurrentUser.id(jwt), id, request.agentId());
	}
}
