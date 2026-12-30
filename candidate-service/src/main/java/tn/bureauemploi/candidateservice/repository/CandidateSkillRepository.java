package tn.bureauemploi.candidateservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.bureauemploi.candidateservice.entity.CandidateSkill;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CandidateSkillRepository extends JpaRepository<CandidateSkill, UUID> {
    @Query("select cs from CandidateSkill cs join fetch cs.skill where cs.candidate.id = :candidateId")
    List<CandidateSkill> findAllWithSkill(@Param("candidateId") UUID candidateId);

    /** Les compétences de plusieurs candidats en une seule requête (annuaire). */
    @Query("select cs from CandidateSkill cs join fetch cs.skill s where cs.candidate.id in :candidateIds order by s.name")
    List<CandidateSkill> findAllWithSkillOf(@Param("candidateIds") Collection<UUID> candidateIds);

    Optional<CandidateSkill> findByCandidateIdAndSkillId(UUID candidateId, UUID skillId);
    boolean existsByCandidateIdAndSkillId(UUID candidateId, UUID skillId);
    boolean existsByCandidateId(UUID candidateId);
    void deleteByCandidateId(UUID candidateId);
}
