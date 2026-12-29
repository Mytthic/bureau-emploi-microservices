package tn.bureauemploi.candidateservice.service;

import tn.bureauemploi.candidateservice.mapper.Mappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.SkillRequest;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.SkillResponse;
import tn.bureauemploi.candidateservice.entity.Skill;
import tn.bureauemploi.candidateservice.exception.ConflictException;
import tn.bureauemploi.candidateservice.exception.ResourceNotFoundException;
import tn.bureauemploi.candidateservice.repository.SkillRepository;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SkillService {
    private final SkillRepository skills;

    @Transactional(readOnly = true)
    public List<SkillResponse> list() {
        return skills.findAllByOrderByNameAsc().stream().map(Mappers::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SkillResponse getById(UUID id) {
        return Mappers.toResponse(skills.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Compétence introuvable.")));
    }

    @Transactional
    public SkillResponse create(SkillRequest r) {
        if (skills.existsByNameIgnoreCase(r.name().trim())) {
            throw new ConflictException("Cette compétence existe déjà dans le catalogue.");
        }
        Skill s = new Skill();
        s.setName(r.name().trim());
        s.setCategory(r.category());
        return Mappers.toResponse(skills.save(s));
    }
}
