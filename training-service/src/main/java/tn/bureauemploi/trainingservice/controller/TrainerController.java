package tn.bureauemploi.trainingservice.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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
import tn.bureauemploi.trainingservice.dto.ActiveRequest;
import tn.bureauemploi.trainingservice.dto.TrainerRequest;
import tn.bureauemploi.trainingservice.dto.TrainerResponse;
import tn.bureauemploi.trainingservice.security.CurrentUser;
import tn.bureauemploi.trainingservice.service.TrainerService;

@RestController
@RequestMapping("/api/trainers")
@Tag(name = "1. Trainers")
public class TrainerController {

	private final TrainerService service;

	public TrainerController(TrainerService service) {
		this.service = service;
	}

	@Operation(summary = "FORMATEUR: create my profile")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PostMapping("/me")
	@ResponseStatus(HttpStatus.CREATED)
	public TrainerResponse create(Authentication auth, @Valid @RequestBody TrainerRequest body) {
		return service.createMine(CurrentUser.of(auth).id(), body);
	}

	@Operation(summary = "FORMATEUR: read my profile")
	@PreAuthorize("hasRole('FORMATEUR')")
	@GetMapping("/me")
	public TrainerResponse mine(Authentication auth) {
		return service.findMine(CurrentUser.of(auth).id());
	}

	@Operation(summary = "FORMATEUR: update my profile")
	@PreAuthorize("hasRole('FORMATEUR')")
	@PutMapping("/me")
	public TrainerResponse update(Authentication auth, @Valid @RequestBody TrainerRequest body) {
		return service.updateMine(CurrentUser.of(auth).id(), body);
	}

	@Operation(summary = "ADMIN: list all the trainers")
	@PreAuthorize("hasRole('ADMIN')")
	@GetMapping
	public List<TrainerResponse> all() {
		return service.findAll();
	}

	@Operation(summary = "ADMIN: activate or deactivate a trainer")
	@PreAuthorize("hasRole('ADMIN')")
	@PatchMapping("/{id}/active")
	public TrainerResponse setActive(@PathVariable UUID id, @Valid @RequestBody ActiveRequest body) {
		return service.setActive(id, body.active());
	}
}
