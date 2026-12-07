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
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.bureauemploi.reputationservice.enums.ComplaintStatus;
import tn.bureauemploi.reputationservice.enums.ComplaintType;

/**
 * An OFFICIAL complaint, opened only by Nadia after approving a ComplaintRequest.
 * Table: complaint. Confidential: only agents and admins can read it.
 */
@Entity
@Table(name = "complaint")
@Getter @Setter @NoArgsConstructor
public class Complaint {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private ComplaintType type;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private ComplaintStatus status = ComplaintStatus.OPEN;

	@Column(nullable = false, updatable = false)
	private LocalDateTime openedAt;

	/** Set when the complaint is RESOLVED or ESCALATED. */
	private LocalDateTime closedAt;

	/** How the problem was solved (filled when RESOLVED). */
	@Column(length = 4000)
	private String resolution;

	/** Which authority the case was sent to (filled when ESCALATED), e.g. "Labour inspection". */
	private String escalatedTo;

	/** The request this complaint comes from. 1 request <-> 0..1 complaint,
	 *  so the column is unique: a request can't produce two complaints. */
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "complaint_request_id", nullable = false, unique = true)
	private ComplaintRequest complaintRequest;

	/** The agent in charge. Required: every complaint has exactly one agent. */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "agent_id", nullable = false)
	private MediationAgent agent;

	/** Optional: the follow-up this complaint is about. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "follow_up_id")
	private EmploymentFollowUp followUp;

	@PrePersist
	void onCreate() {
		openedAt = LocalDateTime.now();
	}
}
