package tn.bureauemploi.applicationservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.applicationservice.entity.ApplicationHistory;

public interface ApplicationHistoryRepository extends JpaRepository<ApplicationHistory, UUID> {

	/** Status history of one application, oldest first. */
	List<ApplicationHistory> findByApplicationIdOrderByChangedAtAsc(UUID applicationId);
}
