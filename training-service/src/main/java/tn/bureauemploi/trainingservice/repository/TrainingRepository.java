package tn.bureauemploi.trainingservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import tn.bureauemploi.trainingservice.entity.Training;
import tn.bureauemploi.trainingservice.enums.TrainingStatus;

/** @EntityGraph loads the trainer in the same SQL query (we always show the trainer's name). */
public interface TrainingRepository extends JpaRepository<Training, UUID> {

	@EntityGraph(attributePaths = "trainer")
	List<Training> findByStatusOrderByCreatedAtDesc(TrainingStatus status);

	@EntityGraph(attributePaths = "trainer")
	List<Training> findAllByOrderByCreatedAtDesc();

	@EntityGraph(attributePaths = "trainer")
	List<Training> findByTrainerKeycloakUserIdOrderByCreatedAtDesc(UUID keycloakUserId);

	@Query("select distinct t.category from Training t where t.status <> TrainingStatus.DRAFT")
	List<String> findCategories();
}
