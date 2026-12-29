package tn.bureauemploi.candidateservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CompletionResponse;
import tn.bureauemploi.candidateservice.entity.Candidate;
import tn.bureauemploi.candidateservice.entity.ProfileStatus;
import tn.bureauemploi.candidateservice.repository.*;

import java.util.ArrayList;
import java.util.List;

/** Indicateur de complétude : informatif, ne bloque aucune fonction. */
@Service
@RequiredArgsConstructor
public class CompletionService {

    private static final int TOTAL_SECTIONS = 6;

    private final CvRepository cvs;
    private final DiplomaRepository diplomas;
    private final ExperienceRepository experiences;
    private final CandidateSkillRepository candidateSkills;
    private final JobPreferenceRepository preferences;

    public CompletionResponse evaluate(Candidate c) {
        boolean hasCv = cvs.existsByCandidateId(c.getId());
        boolean hasDiploma = diplomas.existsByCandidateId(c.getId());
        boolean hasExperience = experiences.existsByCandidateId(c.getId());
        boolean hasSkill = candidateSkills.existsByCandidateId(c.getId());
        boolean hasPreferences = preferences.existsByCandidateId(c.getId());

        List<String> missing = new ArrayList<>();
        if (blank(c.getPhone()) || blank(c.getCity()) || blank(c.getEducationLevel())) {
            missing.add("Informations personnelles (téléphone, ville, niveau d'études)");
        }
        if (!hasCv) missing.add("CV");
        if (!hasDiploma) missing.add("Diplôme");
        if (!hasExperience) missing.add("Expérience (emploi ou stage)");
        if (!hasSkill) missing.add("Compétences");
        if (!hasPreferences) missing.add("Préférences d'emploi");

        int done = TOTAL_SECTIONS - missing.size();
        return new CompletionResponse(done * 100 / TOTAL_SECTIONS, missing.isEmpty(), missing);
    }

    /** À appeler dans la transaction de chaque modification du dossier. */
    public void refreshStatus(Candidate c) {
        c.setStatus(evaluate(c).complete() ? ProfileStatus.COMPLETE : ProfileStatus.INCOMPLETE);
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
