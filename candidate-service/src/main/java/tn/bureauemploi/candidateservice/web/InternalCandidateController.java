package tn.bureauemploi.candidateservice.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateResponse;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CvOwnershipResponse;
import tn.bureauemploi.candidateservice.service.CandidateService;
import tn.bureauemploi.candidateservice.service.CvService;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Appels REST synchrones entre services (MS3 candidatures, MS4 formations, MS5 réputation).
 * Réservés au rôle SERVICE (compte de service Keycloak, droits minimaux) et à ADMIN.
 */
@RestController
@RequestMapping("/api/internal/candidates")
@RequiredArgsConstructor
@Tag(name = "API inter-services (MS3, MS4, MS5)")
public class InternalCandidateController {

    private final CandidateService candidateService;
    private final CvService cvService;

    /** Vérification directe d'un candidat par son ID (MS3, MS4, MS5). */
    @GetMapping("/{candidateId}")
    public CandidateResponse byId(@PathVariable UUID candidateId) {
        return candidateService.getById(candidateId);
    }

    /** Résout le claim sub d'un utilisateur en profil Candidate (candidateId utilisé par les autres MS). */
    @GetMapping("/by-keycloak/{keycloakUserId}")
    public CandidateResponse byKeycloakId(@PathVariable UUID keycloakUserId) {
        return candidateService.getMe(keycloakUserId);
    }

    /** MS3 : le CV sélectionné appartient-il bien à ce candidat ? */
    @GetMapping("/{candidateId}/cvs/{cvId}/ownership")
    public CvOwnershipResponse ownership(@PathVariable UUID candidateId, @PathVariable UUID cvId) {
        return cvService.checkOwnership(candidateId, cvId);
    }

    /** MS3 : contenu du CV pour figer la version soumise avec la candidature. */
    @GetMapping("/{candidateId}/cvs/{cvId}/content")
    public ResponseEntity<Resource> content(@PathVariable UUID candidateId, @PathVariable UUID cvId) {
        CvService.DownloadedCv cv = cvService.contentForService(candidateId, cvId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(cv.fileName(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(cv.resource());
    }
}
