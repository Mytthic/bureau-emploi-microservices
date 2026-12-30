package tn.bureauemploi.applicationservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.applicationservice.entity.Interview;

public interface InterviewRepository extends JpaRepository<Interview, UUID> {

	/** Interviews of one application, in chronological order. */
	List<Interview> findByApplicationIdOrderByScheduledAtAsc(UUID applicationId);

	/** Every interview of a candidate, in chronological order. */
	List<Interview> findByApplicationCandidateIdOrderByScheduledAtAsc(UUID candidateId);

	/** Every interview planned by a recruiter, in chronological order. */
	List<Interview> findByRecruiterKeycloakIdOrderByScheduledAtAsc(String recruiterKeycloakId);

	/** The same without the applications hidden by an ADMIN warning. */
	List<Interview> findByRecruiterKeycloakIdAndApplicationWarnedFalseOrderByScheduledAtAsc(String recruiterKeycloakId);
}
