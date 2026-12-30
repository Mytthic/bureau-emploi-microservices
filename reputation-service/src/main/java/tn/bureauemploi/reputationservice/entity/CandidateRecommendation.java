package tn.bureauemploi.reputationservice.entity;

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
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.bureauemploi.reputationservice.enums.RecommendationStatus;

/**
 * A professional reference about a candidate ("Ahmed worked with me for 2 years...").
 * Table: candidate_recommendation.
 *
 * Only readable by the candidate, recruiters, agents and admins: no public rating of people.
 */
@Entity
@Table(name = "candidate_recommendation",
	indexes = @Index(columnList = "candidate_id"))
@Getter @Setter @NoArgsConstructor
public class CandidateRecommendation {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** Id of the Candidate in MS1. External id: no SQL foreign key. */
	@Column(name = "candidate_id", nullable = false)
	private UUID candidateId;

	/** Keycloak id of the author (a former employer or colleague). */
	@Column(nullable = false)
	private UUID authorKeycloakId;

	/** Name of the author, copied from their token when they write (and when they change it). */
	private String authorName;

	/** Company of the author, if they are a recruiter. */
	private String authorCompany;

	/** e.g. "Former manager at TechSolutions (2023-2025)". */
	@Column(nullable = false)
	private String professionalRelationship;

	@Column(nullable = false, length = 2000)
	private String content;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private RecommendationStatus status = RecommendationStatus.PENDING;

	/** Nadia's explanation when she rejects it. */
	@Column(length = 1000)
	private String moderationNote;

	/** Why the candidate contested it. */
	@Column(length = 1000)
	private String disputeReason;

	/** The agent who checked it (0..1). */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "agent_id")
	private MediationAgent agent;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@PrePersist
	void onCreate() {
		createdAt = LocalDateTime.now();
	}
}
