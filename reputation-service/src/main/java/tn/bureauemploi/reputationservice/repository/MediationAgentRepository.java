package tn.bureauemploi.reputationservice.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.reputationservice.entity.MediationAgent;

/**
 * Database access for MediationAgent.
 * Spring Data reads the method NAME and writes the SQL itself, e.g.
 * findByKeycloakUserId -> SELECT * FROM mediation_agent WHERE keycloak_user_id = ?
 */
public interface MediationAgentRepository extends JpaRepository<MediationAgent, UUID> {

	Optional<MediationAgent> findByKeycloakUserId(UUID keycloakUserId);

	boolean existsByKeycloakUserId(UUID keycloakUserId);

	List<MediationAgent> findByActive(boolean active);
}
