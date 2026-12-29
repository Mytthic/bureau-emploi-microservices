package tn.bureauemploi.candidateservice.dto;

import jakarta.validation.constraints.*;
import tn.bureauemploi.candidateservice.entity.ContractType;
import tn.bureauemploi.candidateservice.entity.ProfileStatus;
import tn.bureauemploi.candidateservice.entity.SkillLevel;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class CandidateDtos {
    private CandidateDtos() {}

    // ----- Profil -----
    public record CandidateRequest(
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @Size(max = 30) String phone,
            @Size(max = 100) String city,
            @Size(max = 100) String educationLevel) {}

    /** PATCH : seuls les champs non nuls sont modifiés. */
    public record CandidateUpdateRequest(
            @Size(min = 1, max = 100) @Pattern(regexp = ".*\\S.*", message = "must not be empty") String firstName,
            @Size(min = 1, max = 100) @Pattern(regexp = ".*\\S.*", message = "must not be empty") String lastName,
            @Size(max = 30) String phone,
            @Size(max = 100) String city,
            @Size(max = 100) String educationLevel) {}

    public record CandidateResponse(UUID id, UUID keycloakUserId, String firstName, String lastName,
                                    String phone, String city, String educationLevel, ProfileStatus status) {}

    /** Vue limitée aux informations utiles à un recrutement (ni téléphone, ni identifiant Keycloak). */
    public record CandidateSummary(UUID id, String firstName, String lastName, String city,
                                   String educationLevel, ProfileStatus status) {}

    /**
     * Le nom d'un candidat, pour que les autres services affichent un nom et jamais un identifiant.
     * userId = id Keycloak : c'est l'identifiant que MS3, MS4 et MS5 enregistrent.
     */
    public record CandidateName(UUID userId, String fullName, String city) {}

    /** Dossier professionnel autorisé en consultation (recrutement / médiation / supervision), sans téléphone ni storageKey. */
    public record CandidateProfileSummary(
            CandidateSummary candidate,
            CvResponse primaryCv,
            List<DiplomaResponse> diplomas,
            List<ExperienceResponse> experiences,
            List<CandidateSkillResponse> skills,
            JobPreferenceResponse preferences) {}

    // ----- CV -----
    public record CvResponse(UUID id, String fileName, Boolean isPrimary, LocalDateTime uploadedAt) {}

    public record CvOwnershipResponse(UUID candidateId, UUID cvId, boolean owned) {}

    // ----- Diplômes -----
    public record DiplomaRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 200) String institution,
            @Size(max = 200) String specialty,
            @NotNull @Min(1950) @Max(2100) Integer graduationYear) {}

    public record DiplomaResponse(UUID id, String title, String institution, String specialty, Integer graduationYear) {}

    // ----- Expériences -----
    public record ExperienceRequest(
            @NotBlank @Size(max = 200) String position,
            @NotBlank @Size(max = 200) String company,
            @NotNull LocalDate startDate,
            LocalDate endDate,
            @Size(max = 2000) String description) {}

    public record ExperienceResponse(UUID id, String position, String company, LocalDate startDate,
                                     LocalDate endDate, String description) {}

    // ----- Compétences -----
    public record SkillRequest(@NotBlank @Size(max = 100) String name, @Size(max = 100) String category) {}

    public record SkillResponse(UUID id, String name, String category) {}

    public record CandidateSkillRequest(
            @NotNull UUID skillId,
            @NotNull SkillLevel level,
            @Min(0) @Max(60) Integer yearsExperience) {}

    public record CandidateSkillUpdateRequest(@NotNull SkillLevel level, @Min(0) @Max(60) Integer yearsExperience) {}

    public record CandidateSkillResponse(UUID id, SkillResponse skill, SkillLevel level, Integer yearsExperience) {}

    // ----- Préférences -----
    public record JobPreferenceRequest(
            @NotBlank @Size(max = 200) String desiredPosition,
            @Size(max = 100) String preferredCity,
            @NotNull ContractType contractType,
            Boolean remoteAccepted) {}

    public record JobPreferenceResponse(UUID id, String desiredPosition, String preferredCity,
                                        ContractType contractType, Boolean remoteAccepted) {}

    // ----- Complétude -----
    public record CompletionResponse(int percentage, boolean complete, List<String> missing) {}
}
