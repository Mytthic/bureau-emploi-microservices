package tn.bureauemploi.trainingservice.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.trainingservice.dto.TrainerRequest;
import tn.bureauemploi.trainingservice.dto.TrainerResponse;
import tn.bureauemploi.trainingservice.entity.Trainer;
import tn.bureauemploi.trainingservice.exception.ConflictException;
import tn.bureauemploi.trainingservice.exception.NotFoundException;
import tn.bureauemploi.trainingservice.mapper.TrainingMapper;
import tn.bureauemploi.trainingservice.messaging.OutboxService;
import tn.bureauemploi.trainingservice.repository.TrainerRepository;

/** Trainer profiles. A FORMATEUR must have an ACTIVE profile before managing trainings. */
@Service
@Transactional
public class TrainerService {

	private final TrainerRepository trainers;
	private final OutboxService outbox;

	public TrainerService(TrainerRepository trainers, OutboxService outbox) {
		this.trainers = trainers;
		this.outbox = outbox;
	}

	public TrainerResponse createMine(UUID keycloakUserId, TrainerRequest request) {
		if (trainers.existsByKeycloakUserId(keycloakUserId)) {
			throw new ConflictException("You already have a trainer profile");
		}
		Trainer trainer = new Trainer();
		trainer.setKeycloakUserId(keycloakUserId);
		copy(request, trainer);
		return TrainingMapper.toResponse(trainers.save(trainer));
	}

	@Transactional(readOnly = true)
	public TrainerResponse findMine(UUID keycloakUserId) {
		return TrainingMapper.toResponse(getMine(keycloakUserId));
	}

	public TrainerResponse updateMine(UUID keycloakUserId, TrainerRequest request) {
		Trainer trainer = getMine(keycloakUserId);
		copy(request, trainer);
		return TrainingMapper.toResponse(trainer);
	}

	@Transactional(readOnly = true)
	public List<TrainerResponse> findAll() {
		return trainers.findAllByOrderByLastNameAscFirstNameAsc().stream().map(TrainingMapper::toResponse).toList();
	}

	public TrainerResponse setActive(UUID trainerId, boolean active) {
		Trainer trainer = get(trainerId);
		if (trainer.isActive() != active) {
			trainer.setActive(active);
			outbox.trainerActive(trainer);
		}
		return TrainingMapper.toResponse(trainer);
	}

	// ------------------------------------------------ used by the other services

	/** The profile of the connected trainer, or a clear error if it is missing or deactivated. */
	Trainer requireActive(UUID keycloakUserId) {
		Trainer trainer = trainers.findByKeycloakUserId(keycloakUserId)
				.orElseThrow(() -> new ConflictException("Create your trainer profile first"));
		if (!trainer.isAvailable()) {
			throw new ConflictException("Your trainer profile is deactivated");
		}
		return trainer;
	}

	Trainer get(UUID trainerId) {
		return trainers.findById(trainerId).orElseThrow(() -> new NotFoundException("Trainer not found"));
	}

	private Trainer getMine(UUID keycloakUserId) {
		return trainers.findByKeycloakUserId(keycloakUserId)
				.orElseThrow(() -> new NotFoundException("You have no trainer profile yet"));
	}

	private static void copy(TrainerRequest request, Trainer trainer) {
		trainer.setFirstName(request.firstName().trim());
		trainer.setLastName(request.lastName().trim());
		trainer.setSpecialty(request.specialty().trim());
		trainer.setQualification(request.qualification());
	}
}
