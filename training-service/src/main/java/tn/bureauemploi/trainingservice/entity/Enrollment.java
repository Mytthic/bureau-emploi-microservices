package tn.bureauemploi.trainingservice.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import tn.bureauemploi.trainingservice.enums.EnrollmentStatus;
import tn.bureauemploi.trainingservice.enums.FinalResult;

/** The seat of one candidate in one session, with the progress and the final result. */
@Entity
@Table(name = "enrollment", uniqueConstraints = @UniqueConstraint(
		name = "uq_enrollment_candidate_session", columnNames = { "candidate_id", "session_id" }))
@Getter
@Setter
public class Enrollment {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** TrainingSession 1 <-> 0..* Enrollment */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "session_id", nullable = false, updatable = false)
	private TrainingSession session;

	/** Keycloak id of the candidate: a reference to another service, not a foreign key. */
	@Column(name = "candidate_id", nullable = false, updatable = false)
	private UUID candidateId;

	/** Name read from the token when enrolling, so the trainer and the certificate can show it. */
	@Column(name = "candidate_name", nullable = false, length = 200)
	private String candidateName;

	@Column(name = "enrollment_date", nullable = false)
	private LocalDateTime enrollmentDate;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private EnrollmentStatus status;

	@Column(name = "progress_percentage", nullable = false)
	private int progressPercentage;

	@Enumerated(EnumType.STRING)
	@Column(name = "final_result", length = 10)
	private FinalResult finalResult;
}
