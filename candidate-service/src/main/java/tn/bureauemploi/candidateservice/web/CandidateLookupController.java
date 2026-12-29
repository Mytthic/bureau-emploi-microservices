package tn.bureauemploi.candidateservice.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateName;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateProfileSummary;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateSummary;
import tn.bureauemploi.candidateservice.exception.BadRequestException;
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

    /** Tout utilisateur connecté : les noms qui correspondent à des ids Keycloak (100 au plus). */
    @GetMapping("/names")
    public List<CandidateName> names(@RequestParam List<UUID> ids) {
        if (ids.size() > 100) {
            throw new BadRequestException("100 candidates maximum.");
        }
        return candidateService.names(ids);
    }

    /** CANDIDAT, RECRUTEUR : retrouver une personne par son nom, pour la recommander (MS5). */
    @GetMapping("/search")
    public List<CandidateName> search(@RequestParam String name) {
        return candidateService.searchByName(name);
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
