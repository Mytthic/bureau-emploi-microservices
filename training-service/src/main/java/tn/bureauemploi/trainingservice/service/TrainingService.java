package tn.bureauemploi.trainingservice.service;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.trainingservice.dto.TrainingRequest;
import tn.bureauemploi.trainingservice.dto.TrainingResponse;
import tn.bureauemploi.trainingservice.entity.Trainer;
import tn.bureauemploi.trainingservice.entity.Training;
import tn.bureauemploi.trainingservice.enums.SessionStatus;
import tn.bureauemploi.trainingservice.enums.TrainingStatus;
import tn.bureauemploi.trainingservice.exception.ConflictException;
import tn.bureauemploi.trainingservice.exception.ForbiddenException;
import tn.bureauemploi.trainingservice.exception.NotFoundException;
import tn.bureauemploi.trainingservice.mapper.TrainingMapper;
import tn.bureauemploi.trainingservice.repository.TrainingRepository;
import tn.bureauemploi.trainingservice.repository.TrainingSessionRepository;
import tn.bureauemploi.trainingservice.security.CurrentUser;

/** The catalogue: DRAFT -> APPROVED (admin) -> PUBLISHED (its trainer) -> ARCHIVED. */
@Service
@Transactional
public class TrainingService {

	private final TrainingRepository trainings;
	private final TrainingSessionRepository sessions;
	private final TrainerService trainerService;

	public TrainingService(TrainingRepository trainings, TrainingSessionRepository sessions,
			TrainerService trainerService) {
		this.trainings = trainings;
		this.sessions = sessions;
		this.trainerService = trainerService;
	}

	// ---------------------------------------------------------------- reading

	/** Public catalogue: only PUBLISHED trainings, with two optional filters. */
	@Transactional(readOnly = true)
	public List<TrainingResponse> catalogue(String category, String search) {
		return trainings.findByStatusOrderByCreatedAtDesc(TrainingStatus.PUBLISHED).stream()
				.filter(t -> isBlank(category) || t.getCategory().equalsIgnoreCase(category.trim()))
				.filter(t -> isBlank(search) || contains(t.getTitle(), search) || contains(t.getDescription(), search))
				.map(TrainingMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<TrainingResponse> findMine(UUID keycloakUserId) {
		return trainings.findByTrainerKeycloakUserIdOrderByCreatedAtDesc(keycloakUserId).stream()
				.map(TrainingMapper::toResponse).toList();
	}

	/** ADMIN: everything, or one status (DRAFT = what waits for approval). */
	@Transactional(readOnly = true)
	public List<TrainingResponse> findAll(TrainingStatus status) {
		List<Training> list = status == null
				? trainings.findAllByOrderByCreatedAtDesc()
				: trainings.findByStatusOrderByCreatedAtDesc(status);
		return list.stream().map(TrainingMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public TrainingResponse findById(UUID id, CurrentUser user) {
		return TrainingMapper.toResponse(getVisible(id, user));
	}

	// ---------------------------------------------------------------- trainer

	public TrainingResponse create(CurrentUser user, TrainingRequest request) {
		Trainer trainer = trainerService.requireActive(user.id());
		Training training = new Training();
		training.setTrainer(trainer);
		copy(request, training);
		return TrainingMapper.toResponse(trainings.save(training));
	}

	public TrainingResponse update(UUID id, CurrentUser user, TrainingRequest request) {
		Training training = getOwned(id, user);
		if (training.getStatus() != TrainingStatus.DRAFT && training.getStatus() != TrainingStatus.APPROVED) {
			throw new ConflictException("A " + training.getStatus() + " training can no longer be edited");
		}
		copy(request, training);
		training.setStatus(TrainingStatus.DRAFT);   // the admin must approve the new version
		return TrainingMapper.toResponse(training);
	}

	public TrainingResponse publish(UUID id, CurrentUser user) {
		Training training = getOwned(id, user);
		move(training, TrainingStatus.APPROVED, TrainingStatus.PUBLISHED);
		return TrainingMapper.toResponse(training);
	}

	/** The trainer who owns it, or an ADMIN. Not while a session is planned or running. */
	public TrainingResponse archive(UUID id, CurrentUser user) {
		Training training = user.admin() ? get(id) : getOwned(id, user);
		if (training.getStatus() == TrainingStatus.ARCHIVED) {
			throw new ConflictException("This training is already archived");
		}
		if (sessions.existsByTrainingIdAndStatusIn(id, List.of(SessionStatus.SCHEDULED, SessionStatus.IN_PROGRESS))) {
			throw new ConflictException("Finish or cancel the sessions of this training before archiving it");
		}
		training.setStatus(TrainingStatus.ARCHIVED);
		return TrainingMapper.toResponse(training);
	}

	// ---------------------------------------------------------------- admin

	public TrainingResponse approve(UUID id) {
		Training training = get(id);
		move(training, TrainingStatus.DRAFT, TrainingStatus.APPROVED);
		return TrainingMapper.toResponse(training);
	}

	// ------------------------------------------------ used by the other services

	Training getOwned(UUID id, CurrentUser user) {
		Trainer trainer = trainerService.requireActive(user.id());
		Training training = get(id);
		if (!training.getTrainer().getId().equals(trainer.getId())) {
			throw new ForbiddenException("This training belongs to another trainer");
		}
		return training;
	}

	/** PUBLISHED: everyone. Other statuses: only its trainer and the admin (404 for the others). */
	Training getVisible(UUID id, CurrentUser user) {
		Training training = get(id);
		boolean visible = training.getStatus() == TrainingStatus.PUBLISHED || user.admin()
				|| training.getTrainer().getKeycloakUserId().equals(user.id());
		if (!visible) {
			throw new NotFoundException("Training not found");
		}
		return training;
	}

	private Training get(UUID id) {
		return trainings.findById(id).orElseThrow(() -> new NotFoundException("Training not found"));
	}

	private static void move(Training training, TrainingStatus from, TrainingStatus to) {
		if (training.getStatus() != from) {
			throw new ConflictException("The training is " + training.getStatus() + ": only a " + from
					+ " training can become " + to);
		}
		training.setStatus(to);
	}

	private static void copy(TrainingRequest request, Training training) {
		training.setTitle(request.title().trim());
		training.setDescription(request.description().trim());
		training.setCategory(request.category().trim());
		training.setDurationHours(request.durationHours());
		training.setPrerequisites(request.prerequisites());
	}

	private static boolean isBlank(String text) {
		return text == null || text.isBlank();
	}

	private static boolean contains(String text, String search) {
		return text.toLowerCase(Locale.ROOT).contains(search.trim().toLowerCase(Locale.ROOT));
	}
}
