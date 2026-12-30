package tn.bureauemploi.candidateservice.mapper;

import tn.bureauemploi.candidateservice.dto.CandidateDtos.*;
import tn.bureauemploi.candidateservice.entity.*;

import java.util.List;

/** Conversions entité -> DTO (la storageKey n'est jamais exposée). */
public final class Mappers {
    private Mappers() {}

    public static CandidateResponse toResponse(Candidate c) {
        return new CandidateResponse(c.getId(), c.getKeycloakUserId(), c.getFirstName(), c.getLastName(),
                c.getPhone(), c.getCity(), c.getEducationLevel(), c.getStatus(), c.isVisibleToRecruiters());
    }

    public static CandidateSummary toSummary(Candidate c) {
        return new CandidateSummary(c.getId(), c.getFirstName(), c.getLastName(), c.getCity(),
                c.getEducationLevel(), c.getStatus());
    }

    public static CandidateListItem toListItem(Candidate c, List<String> skills) {
        return new CandidateListItem(c.getId(), c.getFirstName(), c.getLastName(), c.getCity(),
                c.getEducationLevel(), c.getStatus(), skills);
    }

    public static CandidateName toName(Candidate c) {
        return new CandidateName(c.getKeycloakUserId(), c.getFirstName() + " " + c.getLastName(), c.getCity());
    }

    public static CvResponse toResponse(Cv cv) {
        return new CvResponse(cv.getId(), cv.getFileName(), cv.getIsPrimary(), cv.getUploadedAt());
    }

    public static DiplomaResponse toResponse(Diploma d) {
        return new DiplomaResponse(d.getId(), d.getTitle(), d.getInstitution(), d.getSpecialty(), d.getGraduationYear());
    }

    public static CertificateResponse toResponse(Certificate c) {
        return new CertificateResponse(c.getId(), c.getTrainingTitle(), c.getIssueDate(), c.getVerificationCode());
    }

    public static ExperienceResponse toResponse(Experience e) {
        return new ExperienceResponse(e.getId(), e.getPosition(), e.getCompany(), e.getStartDate(),
                e.getEndDate(), e.getDescription());
    }

    public static SkillResponse toResponse(Skill s) {
        return new SkillResponse(s.getId(), s.getName(), s.getCategory());
    }

    public static CandidateSkillResponse toResponse(CandidateSkill cs) {
        return new CandidateSkillResponse(cs.getId(), toResponse(cs.getSkill()), cs.getLevel(), cs.getYearsExperience());
    }

    public static JobPreferenceResponse toResponse(JobPreference p) {
        return new JobPreferenceResponse(p.getId(), p.getDesiredPosition(), p.getPreferredCity(),
                p.getContractType(), p.getRemoteAccepted());
    }
}
