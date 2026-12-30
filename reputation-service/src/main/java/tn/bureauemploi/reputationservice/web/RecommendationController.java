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
import tn.bureauemploi.reputationservice.dto.DisputeRequest;
import tn.bureauemploi.reputationservice.dto.ModerationRequest;
import tn.bureauemploi.reputationservice.dto.RecommendationRequest;
import tn.bureauemploi.reputationservice.dto.RecommendationResponse;
import tn.bureauemploi.reputationservice.dto.RecommendationView;
import tn.bureauemploi.reputationservice.enums.RecommendationStatus;
import tn.bureauemploi.reputationservice.security.CurrentUser;
import tn.bureauemploi.reputationservice.service.RecommendationService;

/**
 * Professional recommendations about candidates.  Gateway: http://localhost:8080/api/recommendations
 *
 *   POST /api/recommendations                      CANDIDAT, RECRUTEUR   write one (PENDING)
 *   GET  /api/recommendations/written              CANDIDAT, RECRUTEUR   the ones I wrote
 *   GET  /api/recommendations/me                   CANDIDAT              the ones about me
 *   GET  /api/recommendations/candidate/{id}       RECRUTEUR, AGENT_MEDIATION, ADMIN   APPROVED ones
 *   GET  /api/recommendations?status=PENDING       AGENT_MEDIATION, ADMIN   queue / audit
 *   POST /api/recommendations/{id}/moderate        AGENT_MEDIATION       APPROVE or REJECT
 *   POST /api/recommendations/{id}/dispute         CANDIDAT              contest one about me
 */
@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

	private final RecommendationService service;

	public RecommendationController(RecommendationService service) {
		this.service = service;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('CANDIDAT','RECRUTEUR')")
	public RecommendationResponse create(@AuthenticationPrincipal Jwt jwt, Authentication auth,
			@Valid @RequestBody RecommendationRequest request) {
		return service.create(CurrentUser.id(jwt), CurrentUser.fullName(jwt),
				CurrentUser.hasRole(auth, "RECRUTEUR"), request);
	}

	@GetMapping("/written")
	@PreAuthorize("hasAnyRole('CANDIDAT','RECRUTEUR')")
	public List<RecommendationResponse> written(@AuthenticationPrincipal Jwt jwt) {
		return service.written(CurrentUser.id(jwt));
	}

	@GetMapping("/me")
	@PreAuthorize("hasRole('CANDIDAT')")
	public List<RecommendationView> aboutMe(@AuthenticationPrincipal Jwt jwt) {
		return service.aboutMe(CurrentUser.id(jwt));
	}

	@GetMapping("/candidate/{candidateId}")
	@PreAuthorize("hasAnyRole('RECRUTEUR','AGENT_MEDIATION','ADMIN')")
	public List<RecommendationView> approvedFor(@PathVariable UUID candidateId) {
		return service.approvedFor(candidateId);
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public List<RecommendationResponse> findAll(@RequestParam(required = false) RecommendationStatus status) {
		return service.findAll(status);
	}

	@PostMapping("/{id}/moderate")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public RecommendationResponse moderate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody ModerationRequest request) {
		return service.moderate(CurrentUser.id(jwt), id, request);
	}

	@PostMapping("/{id}/dispute")
	@PreAuthorize("hasRole('CANDIDAT')")
	public RecommendationView dispute(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody DisputeRequest request) {
		return service.dispute(CurrentUser.id(jwt), id, request);
	}
}
