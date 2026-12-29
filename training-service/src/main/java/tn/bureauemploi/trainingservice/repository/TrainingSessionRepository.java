package tn.bureauemploi.trainingservice.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import tn.bureauemploi.trainingservice.entity.TrainingSession;
import tn.bureauemploi.trainingservice.enums.SessionStatus;

public interface TrainingSessionRepository extends JpaRepository<TrainingSession, UUID> {

	/**
	 * SELECT ... FOR UPDATE: the row stays locked until the end of the transaction.
	 * Two candidates who want the last seat are handled one after the other,
	 * so a session can never be overbooked.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from TrainingSession s where s.id = :id")
	Optional<TrainingSession> lockById(@Param("id") UUID id);

	@EntityGraph(attributePaths = { "training", "trainer" })
	List<TrainingSession> findByTrainingIdOrderByStartDateAsc(UUID trainingId);

	@EntityGraph(attributePaths = { "training", "trainer" })
	List<TrainingSession> findByTrainerKeycloakUserIdOrderByStartDateDesc(UUID keycloakUserId);

	boolean existsByTrainingIdAndStatusIn(UUID trainingId, Collection<SessionStatus> statuses);
}
