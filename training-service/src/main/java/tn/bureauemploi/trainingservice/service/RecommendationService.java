package tn.bureauemploi.trainingservice.service;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.trainingservice.client.MissingSkills;
import tn.bureauemploi.trainingservice.dto.RecommendationResponse;
import tn.bureauemploi.trainingservice.entity.Training;
import tn.bureauemploi.trainingservice.enums.EnrollmentStatus;
import tn.bureauemploi.trainingservice.enums.FinalResult;
import tn.bureauemploi.trainingservice.mapper.TrainingMapper;
import tn.bureauemploi.trainingservice.repository.EnrollmentRepository;

/** "Trainings for you": they teach a skill that open offers ask and that the candidate does not have. */
@Service
@Transactional(readOnly = true)
public class RecommendationService {

	private final TrainingService trainingService;
	private final EnrollmentRepository enrollments;
	private final MissingSkills missingSkills;

	public RecommendationService(TrainingService trainingService, EnrollmentRepository enrollments,
			MissingSkills missingSkills) {
		this.trainingService = trainingService;
		this.enrollments = enrollments;
		this.missingSkills = missingSkills;
	}

	/** The training useful for the most offers comes first. */
	public List<RecommendationResponse> recommend(UUID candidateId) {
		List<List<String>> offers = missingSkills.ofTheCandidate();
		Set<UUID> followed = enrollments.findByCandidateIdOrderByEnrollmentDateDesc(candidateId).stream()
				.filter(e -> e.getStatus() != EnrollmentStatus.CANCELLED && e.getFinalResult() != FinalResult.FAILED)
				.map(e -> e.getSession().getTraining().getId()).collect(Collectors.toSet());
		return trainingService.published()
				.filter(training -> !followed.contains(training.getId()))
				.map(training -> compare(training, offers))
				.filter(recommendation -> recommendation.offers() > 0)
				.sorted(Comparator.comparingInt(RecommendationResponse::offers).reversed())
				.toList();
	}

	private static RecommendationResponse compare(Training training, List<List<String>> offers) {
		Set<String> taught = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
		int useful = 0;
		for (List<String> missing : offers) {
			List<String> learned = missing.stream().filter(skill -> teaches(training, skill)).toList();
			taught.addAll(learned);
			useful += learned.isEmpty() ? 0 : 1;
		}
		return new RecommendationResponse(TrainingMapper.toResponse(training), List.copyOf(taught), useful);
	}

	/** In the skills chosen by the trainer, or as a whole word of the title ("Java" is not in "JavaScript"). */
	static boolean teaches(Training training, String skill) {
		String name = skill.trim();
		return training.getSkills().stream().anyMatch(name::equalsIgnoreCase)
				|| Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(name) + "(?![\\p{L}\\p{N}+#])",
						Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(training.getTitle()).find();
	}
}
