package tn.bureauemploi.applicationservice.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.applicationservice.entity.InterviewEvaluation;

public interface InterviewEvaluationRepository extends JpaRepository<InterviewEvaluation, UUID> {

	/** At most one evaluation per interview. */
	boolean existsByInterviewId(UUID interviewId);

	Optional<InterviewEvaluation> findByInterviewId(UUID interviewId);
}
