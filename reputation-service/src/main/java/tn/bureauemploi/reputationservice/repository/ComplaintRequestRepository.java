package tn.bureauemploi.reputationservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.reputationservice.entity.ComplaintRequest;
import tn.bureauemploi.reputationservice.enums.ComplaintRequestStatus;

/** Database access for ComplaintRequest. */
public interface ComplaintRequestRepository extends JpaRepository<ComplaintRequest, UUID> {

	/** "My requests" for a candidate, newest first. */
	List<ComplaintRequest> findByRequesterKeycloakIdOrderByCreatedAtDesc(UUID requesterKeycloakId);

	/** Agents' queue: oldest first. */
	List<ComplaintRequest> findByStatusOrderByCreatedAtAsc(ComplaintRequestStatus status);

	List<ComplaintRequest> findAllByOrderByCreatedAtDesc();

	List<ComplaintRequest> findByAgent_IdAndStatus(UUID agentId, ComplaintRequestStatus status);

	long countByStatus(ComplaintRequestStatus status);

	long countByAgent_IdAndStatus(UUID agentId, ComplaintRequestStatus status);
}
