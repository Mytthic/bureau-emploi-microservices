package tn.bureauemploi.reputationservice.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tn.bureauemploi.reputationservice.dto.DashboardResponse;
import tn.bureauemploi.reputationservice.security.CurrentUser;
import tn.bureauemploi.reputationservice.service.DashboardService;

/**
 * Nadia's dashboard.  Gateway: http://localhost:8080/api/mediation/dashboard
 *
 *   GET /api/mediation/dashboard   AGENT_MEDIATION   what is waiting for me
 */
@RestController
@RequestMapping("/api/mediation")
public class MediationController {

	private final DashboardService service;

	public MediationController(DashboardService service) {
		this.service = service;
	}

	@GetMapping("/dashboard")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public DashboardResponse dashboard(@AuthenticationPrincipal Jwt jwt) {
		return service.forAgent(CurrentUser.id(jwt));
	}
}
