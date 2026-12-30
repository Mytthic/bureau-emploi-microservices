package tn.bureauemploi.trainingservice.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import tn.bureauemploi.trainingservice.dto.EnrollmentResponse;
import tn.bureauemploi.trainingservice.dto.SessionRequest;
import tn.bureauemploi.trainingservice.dto.SessionResponse;
import tn.bureauemploi.trainingservice.security.CurrentUser;
import tn.bureauemploi.trainingservice.service.EnrollmentService;
import tn.bureauemploi.trainingservice.service.SessionService;

@RestController
@RequestMapping("/api/sessions")
@Tag(name = "3. Sessions")
public class SessionController {

	private final SessionService service;
	private final EnrollmentService enrollmentService;

	public SessionController(SessionService service, EnrollmentService enrollmentService) {
		this.service = service;
		this.enrollmentService = enrollmentService;
	}

	@Operation(summary = "Any logged-in user: one session")
	@GetMapping("/{id}")
	public SessionResponse byId(@PathVariable UUID id, Authentication auth) {
		return service.findById(id, CurrentUser.of(auth));
	}

	@Operation(summary = "FORMATEUR: the sessions I run")
	@PreAuthorize("hasRole('FORMATEUR')")
	@GetMapping("/mine")
	public List<SessionResponse> mine(Authentication auth) {
		return service.findMine(CurrentUser.of(auth).id());
	}

	@Operation(summary = "FORMATEUR: change a session (after the start: only the place and the link)")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PutMapping("/{id}")
	public SessionResponse update(@PathVariable UUID id, Authentication auth, @Valid @RequestBody SessionRequest body) {
		return service.update(id, CurrentUser.of(auth), body);
	}

	@Operation(summary = "FORMATEUR: start, from the start date (enrollments become IN_PROGRESS)")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PostMapping("/{id}/start")
	public SessionResponse start(@PathVariable UUID id, Authentication auth) {
		return service.start(id, CurrentUser.of(auth));
	}

	@Operation(summary = "FORMATEUR: close, when every candidate has a result")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PostMapping("/{id}/complete")
	public SessionResponse complete(@PathVariable UUID id, Authentication auth) {
		return service.complete(id, CurrentUser.of(auth));
	}

	@Operation(summary = "FORMATEUR: cancel a session that has not started")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PostMapping("/{id}/cancel")
	public SessionResponse cancel(@PathVariable UUID id, Authentication auth) {
		return service.cancel(id, CurrentUser.of(auth));
	}

	@Operation(summary = "CANDIDAT: enroll")
	@PreAuthorize("hasRole('CANDIDAT')")
	@PostMapping("/{id}/enrollments")
	@ResponseStatus(HttpStatus.CREATED)
	public EnrollmentResponse enroll(@PathVariable UUID id, Authentication auth) {
		return enrollmentService.enroll(id, CurrentUser.of(auth));
	}

	@Operation(summary = "FORMATEUR (who runs it) or ADMIN: enrolled candidates")
	@PreAuthorize("hasAnyRole('FORMATEUR','ADMIN')")
	@GetMapping("/{id}/enrollments")
	public List<EnrollmentResponse> enrollments(@PathVariable UUID id, Authentication auth) {
		return enrollmentService.findBySession(id, CurrentUser.of(auth));
	}
}
