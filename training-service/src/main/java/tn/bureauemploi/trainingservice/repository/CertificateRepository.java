package tn.bureauemploi.trainingservice.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.trainingservice.entity.Certificate;

public interface CertificateRepository extends JpaRepository<Certificate, UUID> {

	boolean existsByEnrollmentId(UUID enrollmentId);

	List<Certificate> findByEnrollmentIdIn(Collection<UUID> enrollmentIds);

	@EntityGraph(attributePaths = { "enrollment", "enrollment.session", "enrollment.session.training" })
	List<Certificate> findByEnrollmentCandidateIdOrderByIssueDateDesc(UUID candidateId);

	Optional<Certificate> findByVerificationCode(String verificationCode);
}
