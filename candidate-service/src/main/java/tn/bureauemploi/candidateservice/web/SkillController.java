package tn.bureauemploi.candidateservice.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.SkillRequest;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.SkillResponse;
import tn.bureauemploi.candidateservice.service.SkillService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/skills")
@RequiredArgsConstructor
@Tag(name = "Catalogue de compétences")
public class SkillController {

    private final SkillService service;

    @GetMapping
    public List<SkillResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public SkillResponse get(@PathVariable UUID id) {
        return service.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SkillResponse create(@Valid @RequestBody SkillRequest body) {
        return service.create(body);
    }
}
