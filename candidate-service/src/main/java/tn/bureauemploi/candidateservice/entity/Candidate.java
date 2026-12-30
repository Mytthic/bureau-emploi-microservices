package tn.bureauemploi.candidateservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** Profil professionnel lié au claim "sub" de Keycloak (aucune table User locale, aucun mot de passe). */
@Entity
@Table(name = "candidate")
@Getter @Setter @NoArgsConstructor
public class Candidate {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "keycloak_user_id", nullable = false, unique = true, updatable = false)
    private UUID keycloakUserId;

    @Column(nullable = false, length = 100)
    private String firstName;

    @Column(nullable = false, length = 100)
    private String lastName;

    @Column(length = 30)
    private String phone;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String educationLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProfileStatus status = ProfileStatus.INCOMPLETE;

    /** false = compte bloqué ou désactivé dans user-service (MS0) : absent de l'annuaire. */
    @Column(nullable = false)
    private boolean accountActive = true;

    /** Choix du candidat : apparaître ou non dans l'annuaire des recruteurs. */
    @Column(nullable = false)
    private boolean visibleToRecruiters = true;
}
