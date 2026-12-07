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
import tn.bureauemploi.reputationservice.dto.ApproveRequest;
import tn.bureauemploi.reputationservice.dto.ComplaintRequestCreate;
import tn.bureauemploi.reputationservice.dto.ComplaintRequestResponse;
import tn.bureauemploi.reputationservice.dto.ComplaintResponse;
import tn.bureauemploi.reputationservice.dto.RejectRequest;
import tn.bureauemploi.reputationservice.enums.ComplaintRequestStatus;
import tn.bureauemploi.reputationservice.security.CurrentUser;
import tn.bureauemploi.reputationservice.service.ComplaintRequestService;

/**
 * Complaint requests (Ahmed -> Nadia).  Gateway: http://localhost:8080/api/complaint-requests
 *
 *   POST /api/complaint-requests                  CANDIDAT          send a request (SUBMITTED)
 *   GET  /api/complaint-requests/me               CANDIDAT          my requests + complaint status
 *   GET  /api/complaint-requests?status=SUBMITTED AGENT_MEDIATION, ADMIN   queue
 *   GET  /api/complaint-requests/{id}             AGENT_MEDIATION, ADMIN
 *   POST /api/complaint-requests/{id}/review      AGENT_MEDIATION   take it (UNDER_REVIEW)
 *   POST /api/complaint-requests/{id}/approve     AGENT_MEDIATION   open the official Complaint
 *   POST /api/complaint-requests/{id}/reject      AGENT_MEDIATION   motivated refusal
 */
@RestController
@RequestMapping("/api/complaint-requests")
public class ComplaintRequestController {

	private final ComplaintRequestService service;

	public ComplaintRequestController(ComplaintRequestService service) {
		this.service = service;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('CANDIDAT')")
	public ComplaintRequestResponse create(@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody ComplaintRequestCreate body) {
		return service.create(CurrentUser.id(jwt), body);
	}

	@GetMapping("/me")
	@PreAuthorize("hasRole('CANDIDAT')")
	public List<ComplaintRequestResponse> mine(@AuthenticationPrincipal Jwt jwt) {
		return service.myRequests(CurrentUser.id(jwt));
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public List<ComplaintRequestResponse> findAll(@RequestParam(required = false) ComplaintRequestStatus status) {
		return service.findAll(status);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public ComplaintRequestResponse findById(@PathVariable UUID id) {
		return service.findById(id);
	}

	@PostMapping("/{id}/review")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public ComplaintRequestResponse review(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return service.review(CurrentUser.id(jwt), id);
	}

	@PostMapping("/{id}/approve")
	@ResponseStatus(HttpStatus.CREATED)   // a new Complaint is created
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public ComplaintResponse approve(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody ApproveRequest body) {
		return service.approve(CurrentUser.id(jwt), id, body);
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public ComplaintRequestResponse reject(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody RejectRequest body) {
		return service.reject(CurrentUser.id(jwt), id, body);
	}
}
