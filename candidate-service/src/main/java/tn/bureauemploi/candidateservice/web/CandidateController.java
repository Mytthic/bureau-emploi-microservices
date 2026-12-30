package tn.bureauemploi.candidateservice.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.*;
import tn.bureauemploi.candidateservice.service.CandidateService;

import java.util.List;
import java.util.UUID;

import static tn.bureauemploi.candidateservice.security.SecurityUtils.currentUserId;

@RestController
@RequestMapping("/api/candidates/me")
@RequiredArgsConstructor
@Tag(name = "Dossier du candidat connecté")
public class CandidateController {

    private final CandidateService service;

    // ----- Profil -----
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CandidateResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CandidateRequest body) {
        return service.create(currentUserId(jwt), body);
    }

    @GetMapping
    public CandidateResponse get(@AuthenticationPrincipal Jwt jwt) {
        return service.getMe(currentUserId(jwt));
    }

    @PatchMapping
    public CandidateResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CandidateUpdateRequest body) {
        return service.update(currentUserId(jwt), body);
    }

    /** Le dossier tel que les recruteurs le voient. */
    @GetMapping("/profile")
    public CandidateProfileSummary profile(@AuthenticationPrincipal Jwt jwt) {
        return service.getMyProfileSummary(currentUserId(jwt));
    }

    @GetMapping("/completion")
    public CompletionResponse completion(@AuthenticationPrincipal Jwt jwt) {
        return service.completion(currentUserId(jwt));
    }

    // ----- Diplômes -----
    @GetMapping("/diplomas")
    public List<DiplomaResponse> diplomas(@AuthenticationPrincipal Jwt jwt) {
        return service.listDiplomas(currentUserId(jwt));
    }

    @PostMapping("/diplomas")
    @ResponseStatus(HttpStatus.CREATED)
    public DiplomaResponse addDiploma(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DiplomaRequest body) {
        return service.addDiploma(currentUserId(jwt), body);
    }

    @PutMapping("/diplomas/{id}")
    public DiplomaResponse updateDiploma(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                         @Valid @RequestBody DiplomaRequest body) {
        return service.updateDiploma(currentUserId(jwt), id, body);
    }

    @DeleteMapping("/diplomas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDiploma(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.deleteDiploma(currentUserId(jwt), id);
    }

    // ----- Expériences -----
    @GetMapping("/experiences")
    public List<ExperienceResponse> experiences(@AuthenticationPrincipal Jwt jwt) {
        return service.listExperiences(currentUserId(jwt));
    }

    @PostMapping("/experiences")
    @ResponseStatus(HttpStatus.CREATED)
    public ExperienceResponse addExperience(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ExperienceRequest body) {
        return service.addExperience(currentUserId(jwt), body);
    }

    @PutMapping("/experiences/{id}")
    public ExperienceResponse updateExperience(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                               @Valid @RequestBody ExperienceRequest body) {
        return service.updateExperience(currentUserId(jwt), id, body);
    }

    @DeleteMapping("/experiences/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExperience(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.deleteExperience(currentUserId(jwt), id);
    }

    // ----- Compétences -----
    @GetMapping("/skills")
    public List<CandidateSkillResponse> skills(@AuthenticationPrincipal Jwt jwt) {
        return service.listSkills(currentUserId(jwt));
    }

    @PostMapping("/skills")
    @ResponseStatus(HttpStatus.CREATED)
    public CandidateSkillResponse addSkill(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CandidateSkillRequest body) {
        return service.addSkill(currentUserId(jwt), body);
    }

    @PutMapping("/skills/{skillId}")
    public CandidateSkillResponse updateSkill(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID skillId,
                                              @Valid @RequestBody CandidateSkillUpdateRequest body) {
        return service.updateSkill(currentUserId(jwt), skillId, body);
    }

    @DeleteMapping("/skills/{skillId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeSkill(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID skillId) {
        service.removeSkill(currentUserId(jwt), skillId);
    }

    // ----- Préférences -----
    @GetMapping("/preferences")
    public JobPreferenceResponse preferences(@AuthenticationPrincipal Jwt jwt) {
        return service.getPreferences(currentUserId(jwt));
    }

    @PutMapping("/preferences")
    public JobPreferenceResponse savePreferences(@AuthenticationPrincipal Jwt jwt,
                                                 @Valid @RequestBody JobPreferenceRequest body) {
        return service.savePreferences(currentUserId(jwt), body);
    }
}
