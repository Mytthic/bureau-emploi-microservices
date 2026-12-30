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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.bureauemploi.applicationservice.dto.EvaluationRequest;
import tn.bureauemploi.applicationservice.dto.EvaluationResponse;
import tn.bureauemploi.applicationservice.dto.InterviewResponse;
import tn.bureauemploi.applicationservice.dto.RescheduleInterviewRequest;
import tn.bureauemploi.applicationservice.dto.RescheduleRequest;
import tn.bureauemploi.applicationservice.dto.ScheduleInterviewRequest;
import tn.bureauemploi.applicationservice.security.CurrentUser;
import tn.bureauemploi.applicationservice.service.InterviewService;

/**
 * REST API of interviews and evaluations (MS3 document, section 9).
 * Paths start with /api/applications or /api/interviews: both are routed to MS3 by the gateway.
 */
@RestController
@RequestMapping("/api")
public class InterviewController {

	private final InterviewService interviewService;

	public InterviewController(InterviewService interviewService) {
		this.interviewService = interviewService;
	}

	/** POST /api/applications/{id}/interviews : plan an interview (RECRUTEUR of the offer). 201 Created. */
	@PostMapping("/applications/{applicationId}/interviews")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public ResponseEntity<InterviewResponse> schedule(@PathVariable UUID applicationId,
			@Valid @RequestBody ScheduleInterviewRequest request, @AuthenticationPrincipal Jwt jwt) {
		InterviewResponse created = interviewService.schedule(applicationId, jwt.getSubject(), request);
		return ResponseEntity.created(URI.create("/api/interviews/" + created.id())).body(created);
	}

	/** GET /api/applications/{id}/interviews : interviews of an application (candidate, recruiter of the offer, ADMIN). */
	@GetMapping("/applications/{applicationId}/interviews")
	@PreAuthorize("hasAnyRole('CANDIDAT', 'RECRUTEUR', 'ADMIN')")
	public List<InterviewResponse> list(@PathVariable UUID applicationId,
			@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
		return interviewService.listForApplication(applicationId, jwt.getSubject(),
				CurrentUser.hasRole(authentication, "ADMIN"), CurrentUser.hasRole(authentication, "RECRUTEUR"));
	}

	/** GET /api/interviews/me : my interviews (CANDIDAT: of my applications; RECRUTEUR: the ones I planned). */
	@GetMapping("/interviews/me")
	@PreAuthorize("hasAnyRole('CANDIDAT', 'RECRUTEUR')")
	public List<InterviewResponse> mine(@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
		return interviewService.findMine(jwt.getSubject(), CurrentUser.hasRole(authentication, "RECRUTEUR"));
	}

	/** GET /api/interviews/{id} : one interview (candidate, recruiter of the offer, ADMIN). */
	@GetMapping("/interviews/{id}")
	@PreAuthorize("hasAnyRole('CANDIDAT', 'RECRUTEUR', 'ADMIN')")
	public InterviewResponse one(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt, Authentication authentication) {
		return interviewService.findById(id, jwt.getSubject(),
				CurrentUser.hasRole(authentication, "ADMIN"), CurrentUser.hasRole(authentication, "RECRUTEUR"));
	}

	/** POST /api/interviews/{id}/confirm : the candidate confirms. */
	@PostMapping("/interviews/{id}/confirm")
	@PreAuthorize("hasRole('CANDIDAT')")
	public InterviewResponse confirm(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
		return interviewService.confirm(id, jwt.getSubject());
	}

	/** PATCH /api/interviews/{id}/reschedule : new date (RECRUTEUR). The candidate must confirm again. */
	@PatchMapping("/interviews/{id}/reschedule")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public InterviewResponse reschedule(@PathVariable UUID id, @Valid @RequestBody RescheduleInterviewRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return interviewService.reschedule(id, jwt.getSubject(), request);
	}

	/** POST /api/interviews/{id}/cancel : cancel (the candidate of the application, or the RECRUTEUR of the offer). */
	@PostMapping("/interviews/{id}/cancel")
	@PreAuthorize("hasAnyRole('CANDIDAT', 'RECRUTEUR')")
	public InterviewResponse cancel(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt,
			Authentication authentication) {
		return interviewService.cancel(id, jwt.getSubject(), CurrentUser.hasRole(authentication, "RECRUTEUR"));
	}

	/**
	 * POST /api/interviews/{id}/reschedule-request : the candidate asks for another date.
	 * Body optional: {"reason": "...", "proposedAt": "2027-01-05T14:00:00"}
	 */
	@PostMapping("/interviews/{id}/reschedule-request")
	@PreAuthorize("hasRole('CANDIDAT')")
	public InterviewResponse requestReschedule(@PathVariable UUID id,
			@Valid @RequestBody(required = false) RescheduleRequest request, @AuthenticationPrincipal Jwt jwt) {
		return interviewService.requestReschedule(id, jwt.getSubject(), request);
	}

	/** POST /api/interviews/{id}/complete : the interview took place (RECRUTEUR). */
	@PostMapping("/interviews/{id}/complete")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public InterviewResponse complete(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
		return interviewService.complete(id, jwt.getSubject());
	}

	/** POST /api/interviews/{id}/evaluation : score + feedback + recommendation (RECRUTEUR). 201 Created. */
	@PostMapping("/interviews/{id}/evaluation")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public ResponseEntity<EvaluationResponse> evaluate(@PathVariable UUID id,
			@Valid @RequestBody EvaluationRequest request, @AuthenticationPrincipal Jwt jwt) {
		EvaluationResponse created = interviewService.evaluate(id, jwt.getSubject(), request);
		return ResponseEntity.created(URI.create("/api/interviews/" + id + "/evaluation")).body(created);
	}

	/** PUT /api/interviews/{id}/evaluation : correct the evaluation before the final decision (RECRUTEUR). */
	@PutMapping("/interviews/{id}/evaluation")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public EvaluationResponse updateEvaluation(@PathVariable UUID id, @Valid @RequestBody EvaluationRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return interviewService.updateEvaluation(id, jwt.getSubject(), request);
	}

	/** GET /api/interviews/{id}/evaluation : read the evaluation (RECRUTEUR of the offer, ADMIN). */
	@GetMapping("/interviews/{id}/evaluation")
	@PreAuthorize("hasAnyRole('RECRUTEUR', 'ADMIN')")
	public EvaluationResponse getEvaluation(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt,
			Authentication authentication) {
		return interviewService.getEvaluation(id, jwt.getSubject(), CurrentUser.hasRole(authentication, "ADMIN"));
	}
}
