package tn.bureauemploi.candidateservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

/** Attestation obtenue dans MS4 (copie de l'événement "certificate.issued") : le candidat ne la modifie pas. */
@Entity
@Table(name = "certificate")
@Getter @Setter @NoArgsConstructor
public class Certificate {
    /** L'id de l'attestation dans MS4. */
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @Column(nullable = false, length = 150)
    private String trainingTitle;

    @Column(nullable = false)
    private LocalDate issueDate;

    /** Le recruteur vérifie l'attestation avec ce code. */
    @Column(nullable = false, length = 30)
    private String verificationCode;
}
