package tn.bureauemploi.candidateservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.bureauemploi.candidateservice.entity.Skill;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SkillRepository extends JpaRepository<Skill, UUID> {
    List<Skill> findAllByOrderByNameAsc();
    Optional<Skill> findFirstByNameIgnoreCase(String name);
}
