package tn.bureauemploi.reputationservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.reputationservice.entity.MediationAction;

/** Database access for MediationAction (the mediation log). */
public interface MediationActionRepository extends JpaRepository<MediationAction, UUID> {

	/** All actions of a complaint, in chronological order. */
	List<MediationAction> findByComplaint_IdOrderByActionDateAsc(UUID complaintId);
}
