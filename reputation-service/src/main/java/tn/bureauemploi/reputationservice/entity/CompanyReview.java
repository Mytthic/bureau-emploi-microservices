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
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.bureauemploi.reputationservice.enums.ReviewStatus;

/**
 * A review of a company, written by a candidate who worked there. Table: company_review.
 *
 * There is no Company table anywhere: in MS2 one Recruiter represents one company,
 * so recruiterId IS the company being reviewed.
 */
@Entity
@Table(name = "company_review",
	// one review per candidate per company
	uniqueConstraints = @UniqueConstraint(columnNames = {"recruiter_id", "author_keycloak_id"}),
	// we often search "all reviews of this company"
	indexes = @Index(columnList = "recruiter_id"))
@Getter @Setter @NoArgsConstructor
public class CompanyReview {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** Id of the Recruiter in MS2 (= the company). External id: no SQL foreign key. */
	@Column(name = "recruiter_id", nullable = false)
	private UUID recruiterId;

	/** Keycloak id ("sub") of the candidate who wrote the review. */
	@Column(name = "author_keycloak_id", nullable = false)
	private UUID authorKeycloakId;

	/** Copied from the token, for the agents and the admin only: never sent to the public or the company. */
	private String authorName;

	/** 1 to 5 stars (checked in the request DTO). */
	@Column(nullable = false)
	private int rating;

	@Column(length = 2000)
	private String comment;

	/** Set to true by Nadia once she verified the author really worked at this company. */
	@Column(nullable = false)
	private boolean authorVerified = false;

	@Enumerated(EnumType.STRING)   // stores "PENDING" in the table instead of a number
	@Column(nullable = false, length = 30)
	private ReviewStatus status = ReviewStatus.PENDING;

	/** Nadia's explanation when she rejects the review. */
	@Column(length = 1000)
	private String moderationNote;

	/** Why the recruiter contested the review. */
	@Column(length = 1000)
	private String disputeReason;

	/** The company's public "right to reply". */
	@Column(length = 2000)
	private String recruiterResponse;

	private LocalDateTime respondedAt;

	/** The agent who moderated it (0..1). Real foreign key: agent_id -> mediation_agent.id */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "agent_id")
	private MediationAgent agent;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	/** Called automatically by JPA just before the first INSERT. */
	@PrePersist
	void onCreate() {
		createdAt = LocalDateTime.now();
	}
}
