package tn.bureauemploi.candidateservice.repository;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.bureauemploi.candidateservice.entity.Candidate;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CandidateRepository extends JpaRepository<Candidate, UUID> {
    Optional<Candidate> findByKeycloakUserId(UUID keycloakUserId);
    boolean existsByKeycloakUserId(UUID keycloakUserId);
    List<Candidate> findByKeycloakUserIdIn(Collection<UUID> keycloakUserIds);

    /** Recherche par nom : "ahmed", "ben ali", "ahmed ben" ou "ben ali ahmed" (locate : % et _ sont du texte normal). */
    @Query("""
            select c from Candidate c
            where locate(:text, lower(concat(c.firstName, ' ', c.lastName))) > 0
               or locate(:text, lower(concat(c.lastName, ' ', c.firstName))) > 0
            order by c.lastName, c.firstName""")
    List<Candidate> searchByName(@Param("text") String lowerCaseText, Limit limit);
}
