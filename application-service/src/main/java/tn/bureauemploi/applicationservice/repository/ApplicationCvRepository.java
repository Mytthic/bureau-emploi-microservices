package tn.bureauemploi.applicationservice.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.applicationservice.entity.ApplicationCv;

public interface ApplicationCvRepository extends JpaRepository<ApplicationCv, UUID> {

	Optional<ApplicationCv> findByApplicationId(UUID applicationId);
}
