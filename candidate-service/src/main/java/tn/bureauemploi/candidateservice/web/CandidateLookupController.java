package tn.bureauemploi.candidateservice.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateProfileSummary;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateSummary;
import tn.bureauemploi.candidateservice.service.CandidateService;

import java.util.List;
import java.util.UUID;

/** Consultation limitée (RECRUTEUR, AGENT_MEDIATION, ADMIN) : aucune coordonnée, aucun fichier CV. */
@RestController
@RequestMapping("/api/candidates")
@RequiredArgsConstructor
@Tag(name = "Consultation d'un candidat (recrutement / supervision)")
public class CandidateLookupController {

    private final CandidateService candidateService;

    @GetMapping
    public List<CandidateSummary> list() {
        return candidateService.listSummaries();
    }

    @GetMapping("/{candidateId}")
    public CandidateSummary get(@PathVariable UUID candidateId) {
        return candidateService.getSummaryById(candidateId);
    }

    @GetMapping("/{candidateId}/profile")
    public CandidateProfileSummary profile(@PathVariable UUID candidateId) {
        return candidateService.getProfileSummaryById(candidateId);
    }
}
