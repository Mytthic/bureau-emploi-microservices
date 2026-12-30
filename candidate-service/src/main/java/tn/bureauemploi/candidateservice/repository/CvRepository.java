package tn.bureauemploi.candidateservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.bureauemploi.candidateservice.entity.Cv;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CvRepository extends JpaRepository<Cv, UUID> {
    List<Cv> findByCandidateIdOrderByUploadedAtDesc(UUID candidateId);
    List<Cv> findByCandidateId(UUID candidateId);
    Optional<Cv> findByIdAndCandidateId(UUID id, UUID candidateId);
    Optional<Cv> findFirstByCandidateIdOrderByUploadedAtDesc(UUID candidateId);
    Optional<Cv> findFirstByCandidateIdAndIsPrimaryTrue(UUID candidateId);
    boolean existsByCandidateId(UUID candidateId);
    void deleteByCandidateId(UUID candidateId);
    boolean existsByIdAndCandidateId(UUID id, UUID candidateId);
}
