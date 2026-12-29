package tn.bureauemploi.applicationservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.applicationservice.entity.Application;
import tn.bureauemploi.applicationservice.entity.ApplicationStatus;

/** Database access for applications. Spring writes the SQL from the method names. */
public interface ApplicationRepository extends JpaRepository<Application, UUID> {

	/** Has this candidate already applied to this job offer? (no duplicate applications) */
	boolean existsByCandidateIdAndJobOfferId(UUID candidateId, UUID jobOfferId);

	/** "My applications" for a candidate, newest first. */
	List<Application> findByCandidateIdOrderByAppliedAtDesc(UUID candidateId);

	/** All applications to one job offer, newest first (for the recruiter). */
	List<Application> findByJobOfferIdOrderByAppliedAtDesc(UUID jobOfferId);

	/** Applications in these statuses that are not warned, newest first (recruiter's received list). */
	List<Application> findByStatusInAndWarnedFalseOrderByAppliedAtDesc(java.util.Collection<ApplicationStatus> statuses);

	/** Every application, newest first (ADMIN supervision). */
	List<Application> findAllByOrderByAppliedAtDesc();

	/** Every application with this status, newest first (ADMIN supervision). */
	List<Application> findByStatusOrderByAppliedAtDesc(ApplicationStatus status);
}
