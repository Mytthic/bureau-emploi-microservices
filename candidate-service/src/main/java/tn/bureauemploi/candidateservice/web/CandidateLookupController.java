package tn.bureauemploi.candidateservice.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateListItem;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateName;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateProfileSummary;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateSummary;
import tn.bureauemploi.candidateservice.exception.BadRequestException;
import tn.bureauemploi.candidateservice.service.CandidateService;
import tn.bureauemploi.candidateservice.service.CvService;

import java.util.List;
import java.util.UUID;

/** Consultation limitée (RECRUTEUR, AGENT_MEDIATION, ADMIN) : aucun téléphone, aucun identifiant Keycloak. */
@RestController
@RequestMapping("/api/candidates")
@RequiredArgsConstructor
@Tag(name = "Consultation d'un candidat (recrutement / supervision)")
public class CandidateLookupController {

    private final CandidateService candidateService;
    private final CvService cvService;

    @GetMapping
    public List<CandidateListItem> list(Authentication user) {
        boolean recruiter = user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_RECRUTEUR"));
        return candidateService.listDirectory(recruiter);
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

    /** candidateId : id du dossier, ou id Keycloak (le seul que MS3 enregistre dans une candidature). */
    @GetMapping("/{candidateId}/profile")
    public CandidateProfileSummary profile(@PathVariable UUID candidateId) {
        return candidateService.getProfileSummaryById(candidateId);
    }

    /** Le CV principal. Mêmes identifiants que /profile. */
    @GetMapping("/{candidateId}/cv")
    public ResponseEntity<Resource> cv(@PathVariable UUID candidateId) {
        return CvController.asDownload(cvService.downloadPrimary(candidateId));
    }
}
