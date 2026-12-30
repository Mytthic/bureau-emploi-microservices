package tn.bureauemploi.candidateservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.bureauemploi.candidateservice.entity.Certificate;

import java.util.List;
import java.util.UUID;

public interface CertificateRepository extends JpaRepository<Certificate, UUID> {
    List<Certificate> findByCandidateIdOrderByIssueDateDesc(UUID candidateId);
    void deleteByCandidateId(UUID candidateId);
}
