package tn.bureauemploi.candidateservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.bureauemploi.candidateservice.entity.Experience;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExperienceRepository extends JpaRepository<Experience, UUID> {
    List<Experience> findByCandidateIdOrderByStartDateDesc(UUID candidateId);
    Optional<Experience> findByIdAndCandidateId(UUID id, UUID candidateId);
    boolean existsByCandidateId(UUID candidateId);
    void deleteByCandidateId(UUID candidateId);
}
