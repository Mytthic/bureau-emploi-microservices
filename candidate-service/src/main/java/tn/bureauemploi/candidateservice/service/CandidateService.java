package tn.bureauemploi.candidateservice.service;

import tn.bureauemploi.candidateservice.mapper.Mappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.*;
import tn.bureauemploi.candidateservice.entity.*;
import tn.bureauemploi.candidateservice.exception.BadRequestException;
import tn.bureauemploi.candidateservice.exception.ConflictException;
import tn.bureauemploi.candidateservice.exception.ResourceNotFoundException;
import tn.bureauemploi.candidateservice.messaging.OutboxService;
import tn.bureauemploi.candidateservice.repository.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Profil, diplômes, expériences, compétences et préférences du candidat connecté. */
@Service
@RequiredArgsConstructor
@Transactional
public class CandidateService {

    private final CandidateRepository candidates;
    private final CvRepository cvs;
    private final DiplomaRepository diplomas;
    private final ExperienceRepository experiences;
    private final SkillRepository skills;
    private final CandidateSkillRepository candidateSkills;
    private final JobPreferenceRepository preferences;
    private final CompletionService completion;
    private final OutboxService outbox;

    // ---------- Profil ----------
    public CandidateResponse create(UUID keycloakUserId, CandidateRequest r) {
        if (candidates.existsByKeycloakUserId(keycloakUserId)) {
            throw new ConflictException("Un profil candidat existe déjà pour cet utilisateur.");
        }
        Candidate c = new Candidate();
        c.setKeycloakUserId(keycloakUserId);
        c.setFirstName(r.firstName().trim());
        c.setLastName(r.lastName().trim());
        c.setPhone(r.phone());
        c.setCity(r.city());
        c.setEducationLevel(r.educationLevel());
        c = candidates.save(c);
        completion.refreshStatus(c);
        outbox.record("Candidate", c.getId(), "CandidateProfileCreated", "candidate.profile.created",
                Map.of("candidateId", c.getId(), "keycloakUserId", c.getKeycloakUserId(), "status", c.getStatus().name()));
        return Mappers.toResponse(c);
    }

    @Transactional(readOnly = true)
    public CandidateResponse getMe(UUID keycloakUserId) {
        return Mappers.toResponse(require(keycloakUserId));
    }

    @Transactional(readOnly = true)
    public CandidateResponse getById(UUID candidateId) {
        return Mappers.toResponse(candidates.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidat introuvable.")));
    }

    @Transactional(readOnly = true)
    public List<CandidateSummary> listSummaries() {
        return candidates.findAll().stream().map(Mappers::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public CandidateSummary getSummaryById(UUID candidateId) {
        return Mappers.toSummary(candidates.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidat introuvable.")));
    }

    @Transactional(readOnly = true)
    public CandidateProfileSummary getProfileSummaryById(UUID candidateId) {
        Candidate c = candidates.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidat introuvable."));
        CvResponse primaryCv = cvs.findFirstByCandidateIdAndIsPrimaryTrue(c.getId())
                .map(Mappers::toResponse)
                .orElse(null);
        List<DiplomaResponse> diplomaList = diplomas.findByCandidateIdOrderByGraduationYearDesc(c.getId())
                .stream().map(Mappers::toResponse).toList();
        List<ExperienceResponse> experienceList = experiences.findByCandidateIdOrderByStartDateDesc(c.getId())
                .stream().map(Mappers::toResponse).toList();
        List<CandidateSkillResponse> skillList = candidateSkills.findAllWithSkill(c.getId())
                .stream().map(Mappers::toResponse).toList();
        JobPreferenceResponse pref = preferences.findByCandidateId(c.getId())
                .map(Mappers::toResponse)
                .orElse(null);
        return new CandidateProfileSummary(Mappers.toSummary(c), primaryCv, diplomaList, experienceList, skillList, pref);
    }

    public CandidateResponse update(UUID keycloakUserId, CandidateUpdateRequest r) {
        Candidate c = require(keycloakUserId);
        if (r.firstName() != null) c.setFirstName(r.firstName().trim());
        if (r.lastName() != null) c.setLastName(r.lastName().trim());
        if (r.phone() != null) c.setPhone(r.phone());
        if (r.city() != null) c.setCity(r.city());
        if (r.educationLevel() != null) c.setEducationLevel(r.educationLevel());
        completion.refreshStatus(c);
        outbox.record("Candidate", c.getId(), "CandidateProfileUpdated", "candidate.profile.updated",
                Map.of("candidateId", c.getId(), "status", c.getStatus().name()));
        return Mappers.toResponse(c);
    }

    @Transactional(readOnly = true)
    public CompletionResponse completion(UUID keycloakUserId) {
        return completion.evaluate(require(keycloakUserId));
    }

    // ---------- Diplômes ----------
    @Transactional(readOnly = true)
    public List<DiplomaResponse> listDiplomas(UUID kid) {
        Candidate c = require(kid);
        return diplomas.findByCandidateIdOrderByGraduationYearDesc(c.getId()).stream().map(Mappers::toResponse).toList();
    }

    public DiplomaResponse addDiploma(UUID kid, DiplomaRequest r) {
        Candidate c = require(kid);
        Diploma d = new Diploma();
        d.setCandidate(c);
        applyDiploma(d, r);
        d = diplomas.save(d);
        completion.refreshStatus(c);
        return Mappers.toResponse(d);
    }

    public DiplomaResponse updateDiploma(UUID kid, UUID id, DiplomaRequest r) {
        Candidate c = require(kid);
        Diploma d = diplomas.findByIdAndCandidateId(id, c.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Diplôme introuvable."));
        applyDiploma(d, r);
        return Mappers.toResponse(d);
    }

    public void deleteDiploma(UUID kid, UUID id) {
        Candidate c = require(kid);
        Diploma d = diplomas.findByIdAndCandidateId(id, c.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Diplôme introuvable."));
        diplomas.delete(d);
        completion.refreshStatus(c);
    }

    private void applyDiploma(Diploma d, DiplomaRequest r) {
        d.setTitle(r.title().trim());
        d.setInstitution(r.institution().trim());
        d.setSpecialty(r.specialty());
        d.setGraduationYear(r.graduationYear());
    }

    // ---------- Expériences ----------
    @Transactional(readOnly = true)
    public List<ExperienceResponse> listExperiences(UUID kid) {
        Candidate c = require(kid);
        return experiences.findByCandidateIdOrderByStartDateDesc(c.getId()).stream().map(Mappers::toResponse).toList();
    }

    public ExperienceResponse addExperience(UUID kid, ExperienceRequest r) {
        Candidate c = require(kid);
        Experience e = new Experience();
        e.setCandidate(c);
        applyExperience(e, r);
        e = experiences.save(e);
        completion.refreshStatus(c);
        return Mappers.toResponse(e);
    }

    public ExperienceResponse updateExperience(UUID kid, UUID id, ExperienceRequest r) {
        Candidate c = require(kid);
        Experience e = experiences.findByIdAndCandidateId(id, c.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Expérience introuvable."));
        applyExperience(e, r);
        return Mappers.toResponse(e);
    }

    public void deleteExperience(UUID kid, UUID id) {
        Candidate c = require(kid);
        Experience e = experiences.findByIdAndCandidateId(id, c.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Expérience introuvable."));
        experiences.delete(e);
        completion.refreshStatus(c);
    }

    private void applyExperience(Experience e, ExperienceRequest r) {
        if (r.endDate() != null && r.endDate().isBefore(r.startDate())) {
            throw new BadRequestException("La date de fin doit être postérieure à la date de début.");
        }
        e.setPosition(r.position().trim());
        e.setCompany(r.company().trim());
        e.setStartDate(r.startDate());
        e.setEndDate(r.endDate());
        e.setDescription(r.description());
    }

    // ---------- Compétences ----------
    @Transactional(readOnly = true)
    public List<CandidateSkillResponse> listSkills(UUID kid) {
        Candidate c = require(kid);
        return candidateSkills.findAllWithSkill(c.getId()).stream().map(Mappers::toResponse).toList();
    }

    public CandidateSkillResponse addSkill(UUID kid, CandidateSkillRequest r) {
        Candidate c = require(kid);
        Skill skill = skills.findById(r.skillId())
                .orElseThrow(() -> new ResourceNotFoundException("Compétence absente du catalogue."));
        if (candidateSkills.existsByCandidateIdAndSkillId(c.getId(), skill.getId())) {
            throw new ConflictException("Compétence déjà déclarée.");
        }
        CandidateSkill cs = new CandidateSkill();
        cs.setCandidate(c);
        cs.setSkill(skill);
        cs.setLevel(r.level());
        cs.setYearsExperience(r.yearsExperience());
        cs = candidateSkills.save(cs);
        completion.refreshStatus(c);
        return Mappers.toResponse(cs);
    }

    public CandidateSkillResponse updateSkill(UUID kid, UUID skillId, CandidateSkillUpdateRequest r) {
        Candidate c = require(kid);
        CandidateSkill cs = candidateSkills.findByCandidateIdAndSkillId(c.getId(), skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Compétence non déclarée."));
        cs.setLevel(r.level());
        cs.setYearsExperience(r.yearsExperience());
        return Mappers.toResponse(cs);
    }

    public void removeSkill(UUID kid, UUID skillId) {
        Candidate c = require(kid);
        CandidateSkill cs = candidateSkills.findByCandidateIdAndSkillId(c.getId(), skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Compétence non déclarée."));
        candidateSkills.delete(cs);
        completion.refreshStatus(c);
    }

    // ---------- Préférences (0..1 par candidat) ----------
    @Transactional(readOnly = true)
    public JobPreferenceResponse getPreferences(UUID kid) {
        Candidate c = require(kid);
        return preferences.findByCandidateId(c.getId()).map(Mappers::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Aucune préférence renseignée."));
    }

    public JobPreferenceResponse savePreferences(UUID kid, JobPreferenceRequest r) {
        Candidate c = require(kid);
        JobPreference p = preferences.findByCandidateId(c.getId()).orElseGet(() -> {
            JobPreference n = new JobPreference();
            n.setCandidate(c);
            return n;
        });
        p.setDesiredPosition(r.desiredPosition().trim());
        p.setPreferredCity(r.preferredCity());
        p.setContractType(r.contractType());
        p.setRemoteAccepted(Boolean.TRUE.equals(r.remoteAccepted()));
        p = preferences.save(p);
        completion.refreshStatus(c);
        outbox.record("Candidate", c.getId(), "CandidatePreferencesUpdated", "candidate.preferences.updated",
                Map.of("candidateId", c.getId(), "contractType", p.getContractType().name(),
                        "remoteAccepted", p.getRemoteAccepted()));
        return Mappers.toResponse(p);
    }

    // ---------- util ----------
    public Candidate require(UUID keycloakUserId) {
        return candidates.findByKeycloakUserId(keycloakUserId).orElseThrow(() ->
                new ResourceNotFoundException("Profil introuvable : créez-le d'abord (POST /api/candidates/me)."));
    }
}
