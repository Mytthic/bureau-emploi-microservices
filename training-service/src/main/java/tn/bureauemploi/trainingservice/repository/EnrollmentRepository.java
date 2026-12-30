package tn.bureauemploi.trainingservice.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.trainingservice.entity.Enrollment;
import tn.bureauemploi.trainingservice.enums.EnrollmentStatus;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {

	/** Seats taken = every enrollment that is not CANCELLED. */
	long countBySessionIdAndStatusNot(UUID sessionId, EnrollmentStatus status);

	boolean existsBySessionIdAndStatus(UUID sessionId, EnrollmentStatus status);

	Optional<Enrollment> findByCandidateIdAndSessionId(UUID candidateId, UUID sessionId);

	boolean existsByCandidateIdAndSessionTrainingIdAndStatusNot(UUID candidateId, UUID trainingId,
			EnrollmentStatus status);

	/** Pass (end, start) of the new session: what the candidate already follows on these dates. */
	List<Enrollment> findByCandidateIdAndStatusInAndSessionStartDateLessThanEqualAndSessionEndDateGreaterThanEqual(
			UUID candidateId, Collection<EnrollmentStatus> statuses, LocalDate end, LocalDate start);

	List<Enrollment> findByCandidateIdAndStatusIn(UUID candidateId, Collection<EnrollmentStatus> statuses);

	List<Enrollment> findBySessionIdAndStatusIn(UUID sessionId, Collection<EnrollmentStatus> statuses);

	List<Enrollment> findByCandidateId(UUID candidateId);

	List<Enrollment> findBySessionIdAndStatus(UUID sessionId, EnrollmentStatus status);

	@EntityGraph(attributePaths = { "session", "session.training" })
	List<Enrollment> findBySessionIdOrderByEnrollmentDateAsc(UUID sessionId);

	@EntityGraph(attributePaths = { "session", "session.training" })
	List<Enrollment> findByCandidateIdOrderByEnrollmentDateDesc(UUID candidateId);
}
