package tn.bureauemploi.candidateservice.service;

import tn.bureauemploi.candidateservice.mapper.Mappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.SkillResponse;
import tn.bureauemploi.candidateservice.exception.ResourceNotFoundException;
import tn.bureauemploi.candidateservice.repository.SkillRepository;

import java.util.List;
import java.util.UUID;

/** The known skills, suggested while a candidate types. A new one is created by CandidateService.addSkill. */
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
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found.")));
    }
}
