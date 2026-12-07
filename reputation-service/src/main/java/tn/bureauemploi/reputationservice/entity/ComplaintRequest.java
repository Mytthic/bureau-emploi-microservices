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
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.bureauemploi.reputationservice.enums.ComplaintRequestStatus;

/**
 * A candidate's request for help sent to Nadia. Table: complaint_request.
 *
 * It is NOT an official complaint yet: Nadia checks it first, then either
 * approves it (an official Complaint is created) or rejects it with a reason.
 */
@Entity
@Table(name = "complaint_request")
@Getter @Setter @NoArgsConstructor
public class ComplaintRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** Keycloak id of the candidate who sent the request. */
	@Column(nullable = false)
	private UUID requesterKeycloakId;

	/** The company (Recruiter in MS2) the problem is with. */
	@Column(nullable = false)
	private UUID targetRecruiterId;

	@Column(nullable = false)
	private String subject;

	@Column(nullable = false, length = 4000)
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private ComplaintRequestStatus status = ComplaintRequestStatus.SUBMITTED;

	/** Required when Nadia rejects the request: the candidate must know why. */
	@Column(length = 1000)
	private String rejectionReason;

	/** Optional: the follow-up this problem is about. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "follow_up_id")
	private EmploymentFollowUp followUp;

	/** The agent handling the request (0..1). */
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
