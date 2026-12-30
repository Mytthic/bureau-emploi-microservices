package tn.bureauemploi.reputationservice.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.reputationservice.entity.EmploymentFollowUp;
import tn.bureauemploi.reputationservice.enums.FollowUpStatus;

/** Database access for EmploymentFollowUp. */
public interface EmploymentFollowUpRepository extends JpaRepository<EmploymentFollowUp, UUID> {

	/** Is there already a follow-up for this application? (one per accepted application) */
	boolean existsByApplicationId(UUID applicationId);

	/** Follow-ups of one candidate. */
	List<EmploymentFollowUp> findByCandidateIdOrderByCreatedAtDesc(UUID candidateId);

	List<EmploymentFollowUp> findByStatusOrderByCreatedAtAsc(FollowUpStatus status);

	List<EmploymentFollowUp> findAllByOrderByCreatedAtDesc();

	/** The follow-ups of several candidates, in one query (who really worked where?). */
	List<EmploymentFollowUp> findByCandidateIdIn(Collection<UUID> candidateIds);

	/** The follow-ups an agent still has to finish. */
	List<EmploymentFollowUp> findByAgent_IdAndStatusNot(UUID agentId, FollowUpStatus status);

	long countByAgent_IdAndStatusNot(UUID agentId, FollowUpStatus status);

	long countByStatus(FollowUpStatus status);

	long countByAgent_IdAndStatus(UUID agentId, FollowUpStatus status);
}
