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
import tn.bureauemploi.reputationservice.enums.FollowUpStatus;

/**
 * Follow-up of a candidate after being hired. Table: employment_follow_up.
 *
 * Created when MS3 says an application is ACCEPTED (RabbitMQ event, step 8)
 * or manually by Nadia. It becomes ACTIVE only after Nadia confirms the real hire.
 */
@Entity
@Table(name = "employment_follow_up")
@Getter @Setter @NoArgsConstructor
public class EmploymentFollowUp {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** Id of the Application in MS3. Unique: one follow-up per accepted application
	 *  (so if the same event arrives twice, we don't create two follow-ups). */
	@Column(nullable = false, unique = true)
	private UUID applicationId;

	/** Id of the Candidate in MS1. */
	@Column(nullable = false)
	private UUID candidateId;

	/** Id of the Recruiter (company) in MS2. */
	@Column(nullable = false)
	private UUID recruiterId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private FollowUpStatus status = FollowUpStatus.PENDING_CONFIRMATION;

	/** When Nadia confirmed that the person really started the job.
	 *  Null = not confirmed yet, or never started if the follow-up is CLOSED. */
	private LocalDateTime hireConfirmedAt;

	@Column(length = 2000)
	private String notes;

	/** The agent following this person (0..1). */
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
