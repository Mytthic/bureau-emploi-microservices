package tn.bureauemploi.trainingservice.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.trainingservice.dto.TrainingRequest;
import tn.bureauemploi.trainingservice.dto.TrainingResponse;
import tn.bureauemploi.trainingservice.entity.Trainer;
import tn.bureauemploi.trainingservice.entity.Training;
import tn.bureauemploi.trainingservice.enums.EnrollmentStatus;
import tn.bureauemploi.trainingservice.enums.SessionStatus;
import tn.bureauemploi.trainingservice.enums.TrainingStatus;
import tn.bureauemploi.trainingservice.exception.ConflictException;
import tn.bureauemploi.trainingservice.exception.ForbiddenException;
import tn.bureauemploi.trainingservice.exception.NotFoundException;
import tn.bureauemploi.trainingservice.mapper.TrainingMapper;
import tn.bureauemploi.trainingservice.messaging.OutboxService;
import tn.bureauemploi.trainingservice.repository.EnrollmentRepository;
import tn.bureauemploi.trainingservice.repository.TrainingRepository;
import tn.bureauemploi.trainingservice.repository.TrainingSessionRepository;
import tn.bureauemploi.trainingservice.security.CurrentUser;

/** The catalogue: DRAFT -> SUBMITTED -> APPROVED (admin) -> PUBLISHED (its trainer) -> ARCHIVED. */
@Service
@Transactional
public class TrainingService {

	/** Suggested first; the categories already used by the trainers are added to them. */
	private static final List<String> CATEGORIES = List.of("Information Technology", "Engineering", "Business",
			"Design", "Human Resources", "Languages", "Office tools");

	/** Other names of a category of the list. */
	private static final Map<String, String> SAME_CATEGORY = Map.of("it", "Information Technology",
			"informatique", "Information Technology");

	private final TrainingRepository trainings;
	private final TrainingSessionRepository sessions;
	private final EnrollmentRepository enrollments;
	private final TrainerService trainerService;
	private final OutboxService outbox;

	public TrainingService(TrainingRepository trainings, TrainingSessionRepository sessions,
			EnrollmentRepository enrollments, TrainerService trainerService, OutboxService outbox) {
		this.outbox = outbox;
		this.trainings = trainings;
		this.sessions = sessions;
		this.enrollments = enrollments;
		this.trainerService = trainerService;
	}

	// ---------------------------------------------------------------- reading

	/** Public catalogue: only PUBLISHED trainings of an available trainer, with two optional filters. */
	@Transactional(readOnly = true)
	public List<TrainingResponse> catalogue(String category, String search) {
		return published()
				.filter(t -> isBlank(category) || t.getCategory().equalsIgnoreCase(category.trim()))
				.filter(t -> isBlank(search) || contains(t.getTitle(), search) || contains(t.getDescription(), search))
				.map(TrainingMapper::toResponse).toList();
	}

	/** For the form and the filter: "it" and "IT" must stay one category. */
	@Transactional(readOnly = true)
	public List<String> categories() {
		Set<String> all = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
		all.addAll(CATEGORIES);
		all.addAll(trainings.findCategories());
		return List.copyOf(all);
	}

	@Transactional(readOnly = true)
	public List<TrainingResponse> findMine(UUID keycloakUserId) {
		return trainings.findByTrainerKeycloakUserIdOrderByCreatedAtDesc(keycloakUserId).stream()
				.map(TrainingMapper::toResponse).toList();
	}

	/** ADMIN: everything except the drafts, or one status (SUBMITTED = what waits for approval). */
	@Transactional(readOnly = true)
	public List<TrainingResponse> findAll(TrainingStatus status) {
		List<Training> list = status == null
				? trainings.findAllByOrderByCreatedAtDesc()
				: trainings.findByStatusOrderByCreatedAtDesc(status);
		return list.stream().filter(t -> t.getStatus() != TrainingStatus.DRAFT)
				.map(TrainingMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public TrainingResponse findById(UUID id, CurrentUser user) {
		Training training = getVisible(id, user);
		return TrainingMapper.toResponse(training, manages(training, user));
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
		if (training.getStatus() == TrainingStatus.ARCHIVED) {
			throw new ConflictException("An archived training can no longer be edited");
		}
		copy(request, training);
		if (training.getStatus() != TrainingStatus.DRAFT && training.getStatus() != TrainingStatus.SUBMITTED) {
			training.setStatus(TrainingStatus.SUBMITTED);   // the admin must approve the new version
			outbox.trainingSubmitted(training);
		}
		return TrainingMapper.toResponse(training);
	}

	/** The draft is ready: the admin can read it. */
	public TrainingResponse submit(UUID id, CurrentUser user) {
		Training training = getOwned(id, user);
		move(training, TrainingStatus.DRAFT, TrainingStatus.SUBMITTED);
		training.setRejectionReason(null);
		outbox.trainingSubmitted(training);
		return TrainingMapper.toResponse(training);
	}

	public TrainingResponse publish(UUID id, CurrentUser user) {
		Training training = getOwned(id, user);
		move(training, TrainingStatus.APPROVED, TrainingStatus.PUBLISHED);
		training.setAlreadyPublished(true);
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
		if (!training.getTrainer().getKeycloakUserId().equals(user.id())) {
			outbox.trainingArchived(training);   // by the admin: its trainer must know
		}
		return TrainingMapper.toResponse(training);
	}

	// ---------------------------------------------------------------- admin

	/** A training that was already in the catalogue goes back there: its trainer has nothing more to do. */
	public TrainingResponse approve(UUID id) {
		Training training = get(id);
		move(training, TrainingStatus.SUBMITTED,
				training.isAlreadyPublished() ? TrainingStatus.PUBLISHED : TrainingStatus.APPROVED);
		outbox.trainingApproved(training);
		return TrainingMapper.toResponse(training);
	}

	/** Back to its trainer, with the reason. */
	public TrainingResponse reject(UUID id, String reason) {
		Training training = get(id);
		move(training, TrainingStatus.SUBMITTED, TrainingStatus.DRAFT);
		training.setRejectionReason(reason.trim());
		outbox.trainingRejected(training);
		return TrainingMapper.toResponse(training);
	}

	// ------------------------------------------------ used by the other services

	/** The trainings that a visitor can see. */
	Stream<Training> published() {
		return trainings.findByStatusOrderByCreatedAtDesc(TrainingStatus.PUBLISHED).stream()
				.filter(t -> t.getTrainer().isAvailable());
	}

	Training getOwned(UUID id, CurrentUser user) {
		Trainer trainer = trainerService.requireActive(user.id());
		Training training = get(id);
		if (!training.getTrainer().getId().equals(trainer.getId())) {
			throw new ForbiddenException("This training belongs to another trainer");
		}
		return training;
	}

	/** In the catalogue: everyone. Otherwise: its trainer, the admin and the enrolled candidates (404 for the others). */
	Training getVisible(UUID id, CurrentUser user) {
		Training training = get(id);
		boolean visible = training.getStatus() == TrainingStatus.PUBLISHED && training.getTrainer().isAvailable()
				|| manages(training, user)
				|| user.id() != null && enrollments.existsByCandidateIdAndSessionTrainingIdAndStatusNot(
						user.id(), id, EnrollmentStatus.CANCELLED);
		if (!visible) {
			throw new NotFoundException("Training not found");
		}
		return training;
	}

	private static boolean manages(Training training, CurrentUser user) {
		return user.admin() || training.getTrainer().getKeycloakUserId().equals(user.id());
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

	private void copy(TrainingRequest request, Training training) {
		training.setTitle(request.title().trim());
		training.setDescription(request.description().trim());
		String typed = request.category().trim();
		String category = SAME_CATEGORY.getOrDefault(typed.toLowerCase(Locale.ROOT), typed);
		training.setCategory(categories().stream().filter(category::equalsIgnoreCase).findFirst().orElse(category));
		training.setDurationHours(request.durationHours());
		training.setPrerequisites(request.prerequisites());
		Set<String> skills = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);   // "java" and "Java" = one skill
		if (request.skills() != null) {
			request.skills().forEach(skill -> skills.add(skill.trim()));
		}
		training.getSkills().clear();
		training.getSkills().addAll(skills);
	}

	private static boolean isBlank(String text) {
		return text == null || text.isBlank();
	}

	private static boolean contains(String text, String search) {
		return text.toLowerCase(Locale.ROOT).contains(search.trim().toLowerCase(Locale.ROOT));
	}
}
