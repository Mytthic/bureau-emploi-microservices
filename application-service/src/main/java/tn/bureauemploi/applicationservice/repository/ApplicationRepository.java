package tn.bureauemploi.applicationservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.applicationservice.entity.Application;

/** Database access for applications. Spring writes the SQL from the method names. */
public interface ApplicationRepository extends JpaRepository<Application, UUID> {

	/** Has this candidate already applied to this job offer? (no duplicate applications) */
	boolean existsByCandidateIdAndJobOfferId(UUID candidateId, UUID jobOfferId);

	/** "My applications" for a candidate, newest first. */
	List<Application> findByCandidateIdOrderByAppliedAtDesc(UUID candidateId);

	/** All applications to one job offer, newest first (for the recruiter). */
	List<Application> findByJobOfferIdOrderByAppliedAtDesc(UUID jobOfferId);
}
