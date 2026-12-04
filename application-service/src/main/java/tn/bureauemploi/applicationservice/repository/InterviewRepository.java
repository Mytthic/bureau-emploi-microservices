package tn.bureauemploi.applicationservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.applicationservice.entity.Interview;

public interface InterviewRepository extends JpaRepository<Interview, UUID> {

	/** Interviews of one application, in chronological order. */
	List<Interview> findByApplicationIdOrderByScheduledAtAsc(UUID applicationId);
}
