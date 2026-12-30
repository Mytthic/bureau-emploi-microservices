package tn.bureauemploi.reputationservice.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.reputationservice.entity.Complaint;
import tn.bureauemploi.reputationservice.enums.ComplaintStatus;

/**
 * Database access for Complaint.
 * "ComplaintRequest_Id" = follow the relation complaintRequest, then its id
 * (SQL: WHERE complaint_request_id = ?).
 */
public interface ComplaintRepository extends JpaRepository<Complaint, UUID> {

	Optional<Complaint> findByComplaintRequest_Id(UUID complaintRequestId);

	/** Complaints handled by one agent. */
	List<Complaint> findByAgent_IdOrderByOpenedAtDesc(UUID agentId);

	List<Complaint> findByAgent_IdAndStatusOrderByOpenedAtDesc(UUID agentId, ComplaintStatus status);

	List<Complaint> findAllByOrderByOpenedAtDesc();

	List<Complaint> findByStatusOrderByOpenedAtDesc(ComplaintStatus status);

	List<Complaint> findByAgent_IdAndStatusIn(UUID agentId, Collection<ComplaintStatus> statuses);

	long countByAgent_IdAndStatusIn(UUID agentId, Collection<ComplaintStatus> statuses);
}
