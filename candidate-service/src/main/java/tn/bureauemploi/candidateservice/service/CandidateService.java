package tn.bureauemploi.candidateservice.service;

import tn.bureauemploi.candidateservice.mapper.Mappers;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.*;
import tn.bureauemploi.candidateservice.entity.*;
import tn.bureauemploi.candidateservice.exception.BadRequestException;
import tn.bureauemploi.candidateservice.exception.ConflictException;
import tn.bureauemploi.candidateservice.exception.ResourceNotFoundException;
import tn.bureauemploi.candidateservice.messaging.OutboxService;
import tn.bureauemploi.candidateservice.repository.*;

import java.time.Year;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Profil, diplômes, expériences, compétences et préférences du candidat connecté. */
@Service
@RequiredArgsConstructor
@Transactional
public class CandidateService {

    private final CandidateRepository candidates;
    private final CvRepository cvs;
    private final DiplomaRepository diplomas;
    private final ExperienceRepository experiences;
    private final CertificateRepository certificates;
    private final SkillRepository skills;
    private final CandidateSkillRepository candidateSkills;
    private final JobPreferenceRepository preferences;
    private final CompletionService completion;
    private final OutboxService outbox;
    private final FileStorageService storage;

    // ---------- Profil ----------
    public CandidateResponse create(UUID keycloakUserId, CandidateRequest r) {
        if (candidates.existsByKeycloakUserId(keycloakUserId)) {
            throw new ConflictException("You already have a candidate profile.");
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
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found.")));
    }

    @Transactional(readOnly = true)
    public List<CandidateListItem> listDirectory(boolean forRecruiter) {
        List<Candidate> list = candidates.findByAccountActiveTrueOrderByLastNameAscFirstNameAsc().stream()
                .filter(c -> !forRecruiter || c.isVisibleToRecruiters())
                .toList();
        Map<UUID, List<String>> skillNames = candidateSkills
                .findAllWithSkillOf(list.stream().map(Candidate::getId).toList()).stream()
                .collect(Collectors.groupingBy(cs -> cs.getCandidate().getId(),
                        Collectors.mapping(cs -> cs.getSkill().getName(), Collectors.toList())));
        return list.stream().map(c -> Mappers.toListItem(c, skillNames.getOrDefault(c.getId(), List.of()))).toList();
    }

    /** Les noms des candidats demandés (ids Keycloak). Un candidat sans dossier est absent de la réponse. */
    @Transactional(readOnly = true)
    public List<CandidateName> names(Collection<UUID> keycloakUserIds) {
        return candidates.findByKeycloakUserIdIn(keycloakUserIds).stream().map(Mappers::toName).toList();
    }

    /** Recherche par nom : au moins 2 lettres et 10 résultats au plus, pour ne pas exposer toute la liste. */
    @Transactional(readOnly = true)
    public List<CandidateName> searchByName(String name) {
        String text = name.trim().toLowerCase(Locale.ROOT);
        if (text.length() < 2) {
            throw new BadRequestException("Type at least 2 letters of the name.");
        }
        return candidates.searchByName(text, Limit.of(10)).stream().map(Mappers::toName).toList();
    }

    @Transactional(readOnly = true)
    public CandidateSummary getSummaryById(UUID candidateId) {
        return Mappers.toSummary(candidates.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found.")));
    }

    @Transactional(readOnly = true)
    public CandidateProfileSummary getProfileSummaryById(UUID candidateOrUserId) {
        return profileSummary(requireByAnyId(candidateOrUserId));
    }

    /** Ce que voit un recruteur, montré au candidat lui-même. */
    @Transactional(readOnly = true)
    public CandidateProfileSummary getMyProfileSummary(UUID keycloakUserId) {
        return profileSummary(require(keycloakUserId));
    }

    /** Une candidature (MS3) connaît l'id Keycloak du candidat, l'annuaire connaît l'id du dossier. */
    Candidate requireByAnyId(UUID candidateOrUserId) {
        return candidates.findById(candidateOrUserId)
                .or(() -> candidates.findByKeycloakUserId(candidateOrUserId))
                .orElseThrow(() -> new ResourceNotFoundException("This candidate has no dossier."));
    }

    private CandidateProfileSummary profileSummary(Candidate c) {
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
        return new CandidateProfileSummary(c.getKeycloakUserId(), Mappers.toSummary(c), primaryCv, diplomaList, experienceList, skillList, pref,
                certificates.findByCandidateIdOrderByIssueDateDesc(c.getId()).stream().map(Mappers::toResponse).toList());
    }

    public CandidateResponse update(UUID keycloakUserId, CandidateUpdateRequest r) {
        Candidate c = require(keycloakUserId);
        if (r.firstName() != null) c.setFirstName(r.firstName().trim());
        if (r.lastName() != null) c.setLastName(r.lastName().trim());
        if (r.phone() != null) c.setPhone(r.phone());
        if (r.city() != null) c.setCity(r.city());
        if (r.educationLevel() != null) c.setEducationLevel(r.educationLevel());
        if (r.visibleToRecruiters() != null) c.setVisibleToRecruiters(r.visibleToRecruiters());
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
                .orElseThrow(() -> new ResourceNotFoundException("Diploma not found."));
        applyDiploma(d, r);
        return Mappers.toResponse(d);
    }

    public void deleteDiploma(UUID kid, UUID id) {
        Candidate c = require(kid);
        Diploma d = diplomas.findByIdAndCandidateId(id, c.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Diploma not found."));
        diplomas.delete(d);
        completion.refreshStatus(c);
    }

    private void applyDiploma(Diploma d, DiplomaRequest r) {
        if (r.graduationYear() > Year.now().getValue()) {
            throw new BadRequestException("The graduation year cannot be in the future.");
        }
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
                .orElseThrow(() -> new ResourceNotFoundException("Experience not found."));
        applyExperience(e, r);
        return Mappers.toResponse(e);
    }

    public void deleteExperience(UUID kid, UUID id) {
        Candidate c = require(kid);
        Experience e = experiences.findByIdAndCandidateId(id, c.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Experience not found."));
        experiences.delete(e);
        completion.refreshStatus(c);
    }

    private void applyExperience(Experience e, ExperienceRequest r) {
        if (r.endDate() != null && r.endDate().isBefore(r.startDate())) {
            throw new BadRequestException("The end date must be after the start date.");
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
        Skill skill = findOrCreateSkill(r.name());
        if (candidateSkills.existsByCandidateIdAndSkillId(c.getId(), skill.getId())) {
            throw new ConflictException("You have already added this skill.");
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

    /** The candidate types any skill. "java" and "Java" are the same one: the skill that exists is used again. */
    private Skill findOrCreateSkill(String typed) {
        String name = typed.trim().replaceAll("\\s+", " ");
        return skills.findFirstByNameIgnoreCase(name).orElseGet(() -> {
            Skill skill = new Skill();
            skill.setName(name);
            return skills.save(skill);
        });
    }

    public CandidateSkillResponse updateSkill(UUID kid, UUID skillId, CandidateSkillUpdateRequest r) {
        Candidate c = require(kid);
        CandidateSkill cs = candidateSkills.findByCandidateIdAndSkillId(c.getId(), skillId)
                .orElseThrow(() -> new ResourceNotFoundException("You have not added this skill."));
        cs.setLevel(r.level());
        cs.setYearsExperience(r.yearsExperience());
        return Mappers.toResponse(cs);
    }

    public void removeSkill(UUID kid, UUID skillId) {
        Candidate c = require(kid);
        CandidateSkill cs = candidateSkills.findByCandidateIdAndSkillId(c.getId(), skillId)
                .orElseThrow(() -> new ResourceNotFoundException("You have not added this skill."));
        candidateSkills.delete(cs);
        completion.refreshStatus(c);
    }

    // ---------- Préférences (0..1 par candidat) ----------
    @Transactional(readOnly = true)
    public JobPreferenceResponse getPreferences(UUID kid) {
        Candidate c = require(kid);
        return preferences.findByCandidateId(c.getId()).map(Mappers::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No job preferences yet."));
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

    // ---------- Compte supprimé ----------
    /** The account was deleted: the whole dossier is private data, so it is erased, CV files included. */
    public void eraseDossier(UUID keycloakUserId) {
        candidates.findByKeycloakUserId(keycloakUserId).ifPresent(c -> {
            List<String> files = cvs.findByCandidateId(c.getId()).stream().map(Cv::getStorageKey).toList();
            cvs.deleteByCandidateId(c.getId());
            diplomas.deleteByCandidateId(c.getId());
            experiences.deleteByCandidateId(c.getId());
            certificates.deleteByCandidateId(c.getId());
            candidateSkills.deleteByCandidateId(c.getId());
            preferences.deleteByCandidateId(c.getId());
            candidates.delete(c);
            candidates.flush(); // les fichiers sont supprimés seulement si la base a accepté
            files.forEach(storage::delete);
        });
    }

    // ---------- util ----------
    public Candidate require(UUID keycloakUserId) {
        return candidates.findByKeycloakUserId(keycloakUserId).orElseThrow(() ->
                new ResourceNotFoundException("Profile not found. Create your candidate profile first."));
    }
}
