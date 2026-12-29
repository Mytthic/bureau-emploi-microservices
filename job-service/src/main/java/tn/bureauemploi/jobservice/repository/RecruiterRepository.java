package tn.bureauemploi.jobservice.repository;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.jobservice.entity.Recruiter;
import tn.bureauemploi.jobservice.entity.VerificationStatus;

public interface RecruiterRepository extends JpaRepository<Recruiter, UUID> {
	Optional<Recruiter> findByKeycloakUserId(UUID keycloakUserId);
	boolean existsByRegistrationNumber(String registrationNumber);
	boolean existsByRegistrationNumberAndIdNot(String registrationNumber, UUID id);
	List<Recruiter> findByVerificationStatus(VerificationStatus verificationStatus);
	List<Recruiter> findByVerificationStatusOrderByCompanyNameAsc(VerificationStatus verificationStatus);
}
