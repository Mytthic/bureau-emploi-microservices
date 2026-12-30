package tn.bureauemploi.candidateservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.bureauemploi.candidateservice.entity.Diploma;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DiplomaRepository extends JpaRepository<Diploma, UUID> {
    List<Diploma> findByCandidateIdOrderByGraduationYearDesc(UUID candidateId);
    Optional<Diploma> findByIdAndCandidateId(UUID id, UUID candidateId);
    boolean existsByCandidateId(UUID candidateId);
    void deleteByCandidateId(UUID candidateId);
}
