package tn.bureauemploi.trainingservice.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.trainingservice.entity.Trainer;

public interface TrainerRepository extends JpaRepository<Trainer, UUID> {

	Optional<Trainer> findByKeycloakUserId(UUID keycloakUserId);

	boolean existsByKeycloakUserId(UUID keycloakUserId);

	List<Trainer> findAllByOrderByLastNameAscFirstNameAsc();
}
