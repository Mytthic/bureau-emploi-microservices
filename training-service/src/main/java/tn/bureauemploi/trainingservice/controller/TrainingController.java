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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import tn.bureauemploi.trainingservice.dto.RecommendationResponse;
import tn.bureauemploi.trainingservice.dto.RejectionRequest;
import tn.bureauemploi.trainingservice.dto.SessionRequest;
import tn.bureauemploi.trainingservice.dto.SessionResponse;
import tn.bureauemploi.trainingservice.dto.TrainingRequest;
import tn.bureauemploi.trainingservice.dto.TrainingResponse;
import tn.bureauemploi.trainingservice.enums.TrainingStatus;
import tn.bureauemploi.trainingservice.security.CurrentUser;
import tn.bureauemploi.trainingservice.service.RecommendationService;
import tn.bureauemploi.trainingservice.service.SessionService;
import tn.bureauemploi.trainingservice.service.TrainingService;

@RestController
@RequestMapping("/api/trainings")
@Tag(name = "2. Trainings (catalogue)")
public class TrainingController {

	private final TrainingService service;
	private final SessionService sessionService;
	private final RecommendationService recommendationService;

	public TrainingController(TrainingService service, SessionService sessionService,
			RecommendationService recommendationService) {
		this.service = service;
		this.sessionService = sessionService;
		this.recommendationService = recommendationService;
	}

	// ----- everyone, even without token -----

	@Operation(summary = "PUBLIC: published trainings (filters: category, search)")
	@GetMapping
	public List<TrainingResponse> catalogue(@RequestParam(required = false) String category,
			@RequestParam(required = false) String search) {
		return service.catalogue(category, search);
	}

	@Operation(summary = "PUBLIC: the categories, for the filter and the form of the trainer")
	@GetMapping("/categories")
	public List<String> categories() {
		return service.categories();
	}

	@Operation(summary = "PUBLIC: one training (not published = only its trainer and the admin)")
	@GetMapping("/{id}")
	public TrainingResponse byId(@PathVariable UUID id, Authentication auth) {
		return service.findById(id, CurrentUser.of(auth));
	}

	@Operation(summary = "PUBLIC: sessions of a training, with the seats left")
	@GetMapping("/{id}/sessions")
	public List<SessionResponse> sessions(@PathVariable UUID id, Authentication auth) {
		return sessionService.findByTraining(id, CurrentUser.of(auth));
	}

	// ----- candidate -----

	@Operation(summary = "CANDIDAT: trainings that teach the skills missing for the open job offers")
	@PreAuthorize("hasRole('CANDIDAT')")
	@GetMapping("/recommended")
	public List<RecommendationResponse> recommended(Authentication auth) {
		return recommendationService.recommend(CurrentUser.of(auth).id());
	}

	// ----- trainer -----

	@Operation(summary = "FORMATEUR: my trainings, all statuses")
	@PreAuthorize("hasRole('FORMATEUR')")
	@GetMapping("/mine")
	public List<TrainingResponse> mine(Authentication auth) {
		return service.findMine(CurrentUser.of(auth).id());
	}

	@Operation(summary = "FORMATEUR: create a training (DRAFT)")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TrainingResponse create(Authentication auth, @Valid @RequestBody TrainingRequest body) {
		return service.create(CurrentUser.of(auth), body);
	}

	@Operation(summary = "FORMATEUR: edit my training (once submitted, the admin must approve it again)")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PutMapping("/{id}")
	public TrainingResponse update(@PathVariable UUID id, Authentication auth,
			@Valid @RequestBody TrainingRequest body) {
		return service.update(id, CurrentUser.of(auth), body);
	}

	@Operation(summary = "FORMATEUR: my draft is ready, send it to the admin")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PostMapping("/{id}/submit")
	public TrainingResponse submit(@PathVariable UUID id, Authentication auth) {
		return service.submit(id, CurrentUser.of(auth));
	}

	@Operation(summary = "FORMATEUR: publish my approved training")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PostMapping("/{id}/publish")
	public TrainingResponse publish(@PathVariable UUID id, Authentication auth) {
		return service.publish(id, CurrentUser.of(auth));
	}

	@Operation(summary = "FORMATEUR (owner) or ADMIN: archive")
	@PreAuthorize("hasAnyRole('FORMATEUR','ADMIN')")
	@PostMapping("/{id}/archive")
	public TrainingResponse archive(@PathVariable UUID id, Authentication auth) {
		return service.archive(id, CurrentUser.of(auth));
	}

	@Operation(summary = "FORMATEUR: plan a session")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PostMapping("/{id}/sessions")
	@ResponseStatus(HttpStatus.CREATED)
	public SessionResponse createSession(@PathVariable UUID id, Authentication auth,
			@Valid @RequestBody SessionRequest body) {
		return sessionService.create(id, CurrentUser.of(auth), body);
	}

	// ----- admin -----

	@Operation(summary = "ADMIN: all trainings, or one status (SUBMITTED = waiting for approval)")
	@PreAuthorize("hasRole('ADMIN')")
	@GetMapping("/all")
	public List<TrainingResponse> all(@RequestParam(required = false) TrainingStatus status) {
		return service.findAll(status);
	}

	@Operation(summary = "ADMIN: approve a SUBMITTED training")
	@PreAuthorize("hasRole('ADMIN')")
	@PostMapping("/{id}/approve")
	public TrainingResponse approve(@PathVariable UUID id) {
		return service.approve(id);
	}

	@Operation(summary = "ADMIN: refuse a SUBMITTED training, with the reason")
	@PreAuthorize("hasRole('ADMIN')")
	@PostMapping("/{id}/reject")
	public TrainingResponse reject(@PathVariable UUID id, @Valid @RequestBody RejectionRequest body) {
		return service.reject(id, body.reason());
	}
}
