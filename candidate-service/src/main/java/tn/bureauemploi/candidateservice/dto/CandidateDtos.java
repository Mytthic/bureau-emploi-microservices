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

    /** Entre 8 et 15 chiffres, espaces et indicatif autorisés : "20 123 456", "+216 20 123 456". Vide = effacer. */
    private static final String PHONE = "^$|\\+?(?:[ ().-]*[0-9]){8,15}";
    private static final String PHONE_MESSAGE = "must be a valid phone number, for example +216 20 123 456";

    /** Même liste que EDUCATION_LEVELS dans le front. Vide = effacer. */
    private static final String EDUCATION_LEVELS =
            "^$|Secondary school|Baccalaureate|Vocational diploma|Bachelor|Master|Engineer|PhD|Other";
    private static final String EDUCATION_MESSAGE = "must be chosen in the list";

    // ----- Profil -----
    public record CandidateRequest(
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @Size(max = 30) @Pattern(regexp = PHONE, message = PHONE_MESSAGE) String phone,
            @Size(max = 100) String city,
            @Pattern(regexp = EDUCATION_LEVELS, message = EDUCATION_MESSAGE) String educationLevel) {}

    /** PATCH : seuls les champs non nuls sont modifiés. */
    public record CandidateUpdateRequest(
            @Size(min = 1, max = 100) @Pattern(regexp = ".*\\S.*", message = "must not be empty") String firstName,
            @Size(min = 1, max = 100) @Pattern(regexp = ".*\\S.*", message = "must not be empty") String lastName,
            @Size(max = 30) @Pattern(regexp = PHONE, message = PHONE_MESSAGE) String phone,
            @Size(max = 100) String city,
            @Pattern(regexp = EDUCATION_LEVELS, message = EDUCATION_MESSAGE) String educationLevel,
            Boolean visibleToRecruiters) {}

    public record CandidateResponse(UUID id, UUID keycloakUserId, String firstName, String lastName,
                                    String phone, String city, String educationLevel, ProfileStatus status,
                                    boolean visibleToRecruiters) {}

    /** Vue limitée aux informations utiles à un recrutement (ni téléphone, ni identifiant Keycloak). */
    public record CandidateSummary(UUID id, String firstName, String lastName, String city,
                                   String educationLevel, ProfileStatus status) {}

    /** Une ligne de l'annuaire : la vue limitée et les noms des compétences, pour la recherche. */
    public record CandidateListItem(UUID id, String firstName, String lastName, String city,
                                    String educationLevel, ProfileStatus status, List<String> skills) {}

    /**
     * Le nom d'un candidat, pour que les autres services affichent un nom et jamais un identifiant.
     * userId = id Keycloak : c'est l'identifiant que MS3, MS4 et MS5 enregistrent.
     */
    public record CandidateName(UUID userId, String fullName, String city) {}

    /** Dossier professionnel autorisé en consultation (recrutement / médiation / supervision), sans téléphone ni storageKey. */
    public record CandidateProfileSummary(
            /** Id Keycloak : le front l'utilise pour demander les recommandations à MS5. Jamais affiché. */
            UUID userId,
            CandidateSummary candidate,
            CvResponse primaryCv,
            List<DiplomaResponse> diplomas,
            List<ExperienceResponse> experiences,
            List<CandidateSkillResponse> skills,
            JobPreferenceResponse preferences,
            List<CertificateResponse> certificates) {}

    /** Attestation de MS4 : le code permet de la vérifier. */
    public record CertificateResponse(UUID id, String trainingTitle, LocalDate issueDate, String verificationCode) {}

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
            @NotNull @PastOrPresent(message = "must not be in the future") LocalDate startDate,
            @PastOrPresent(message = "must not be in the future (leave it empty if it is not finished)") LocalDate endDate,
            @Size(max = 2000) String description) {}

    public record ExperienceResponse(UUID id, String position, String company, LocalDate startDate,
                                     LocalDate endDate, String description) {}

    // ----- Compétences -----
    public record SkillResponse(UUID id, String name, String category) {}

    public record CandidateSkillRequest(
            @NotBlank @Size(max = 100)
            @Pattern(regexp = ".*\\p{L}.*", message = "must contain at least one letter") String name,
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
