package tn.bureauemploi.reputationservice.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.reputationservice.entity.CandidateRecommendation;
import tn.bureauemploi.reputationservice.enums.RecommendationStatus;

/** Database access for CandidateRecommendation. */
public interface CandidateRecommendationRepository extends JpaRepository<CandidateRecommendation, UUID> {

	/** Recommendations about a candidate with one status (recruiters only see APPROVED). */
	List<CandidateRecommendation> findByCandidateIdAndStatusOrderByCreatedAtDesc(UUID candidateId,
			RecommendationStatus status);

	/** All recommendations about a candidate (for the candidate himself). */
	List<CandidateRecommendation> findByCandidateIdOrderByCreatedAtDesc(UUID candidateId);

	/** Recommendations written by someone. */
	List<CandidateRecommendation> findByAuthorKeycloakIdOrderByCreatedAtDesc(UUID authorKeycloakId);

	/** Moderation queue: oldest first. */
	List<CandidateRecommendation> findByStatusOrderByCreatedAtAsc(RecommendationStatus status);

	List<CandidateRecommendation> findAllByOrderByCreatedAtDesc();

	long countByStatusIn(Collection<RecommendationStatus> statuses);
}
