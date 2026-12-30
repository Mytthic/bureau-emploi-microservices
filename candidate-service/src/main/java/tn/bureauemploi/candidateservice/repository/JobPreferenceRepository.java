package tn.bureauemploi.candidateservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.bureauemploi.candidateservice.entity.JobPreference;

import java.util.Optional;
import java.util.UUID;

public interface JobPreferenceRepository extends JpaRepository<JobPreference, UUID> {
    Optional<JobPreference> findByCandidateId(UUID candidateId);
    boolean existsByCandidateId(UUID candidateId);
    void deleteByCandidateId(UUID candidateId);
}
