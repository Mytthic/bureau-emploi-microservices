package tn.bureauemploi.applicationservice.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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

/**
 * An interview planned by the recruiter for an application.
 * Application 1 <-> 0..* Interview.
 */
@Entity
@Table(name = "interviews")
public class Interview {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "application_id", nullable = false)
	private Application application;

	@Column(name = "scheduled_at", nullable = false)
	private LocalDateTime scheduledAt;

	@Column(name = "duration_minutes", nullable = false)
	private Integer durationMinutes;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "mode", nullable = false, length = 20)
	private InterviewMode mode;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "status", nullable = false, length = 20)
	private InterviewStatus status;

	/** Keycloak id of the recruiter who planned the interview. */
	@Column(name = "recruiter_keycloak_id", nullable = false, length = 100)
	private String recruiterKeycloakId;

	/** Link of the online meeting (VIDEO interviews only), e.g. https://meet.jit.si/... or a Google Meet link. */
	@Column(name = "meeting_link", length = 500)
	private String meetingLink;

	/** Where an ON_SITE interview takes place (usually the workplace of the job offer). */
	@Column(name = "location", length = 300)
	private String location;

	/** RESCHEDULE_REQUESTED: why the candidate asked for another date, and which date they propose. */
	@Column(name = "reschedule_reason", length = 1000)
	private String rescheduleReason;

	@Column(name = "proposed_at")
	private LocalDateTime proposedAt;

	/** CANCELLED: who cancelled it, "CANDIDATE" or "RECRUITER". */
	@Column(name = "cancelled_by", length = 20)
	private String cancelledBy;

	@PrePersist
	void onCreate() {
		if (status == null) {
			status = InterviewStatus.SCHEDULED;
		}
	}

	// ----- getters / setters -----

	public UUID getId() { return id; }

	public Application getApplication() { return application; }
	public void setApplication(Application application) { this.application = application; }

	public LocalDateTime getScheduledAt() { return scheduledAt; }
	public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }

	public Integer getDurationMinutes() { return durationMinutes; }
	public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }

	public InterviewMode getMode() { return mode; }
	public void setMode(InterviewMode mode) { this.mode = mode; }

	public InterviewStatus getStatus() { return status; }
	public void setStatus(InterviewStatus status) { this.status = status; }

	public String getLocation() { return location; }
	public void setLocation(String location) { this.location = location; }

	public String getRescheduleReason() { return rescheduleReason; }
	public LocalDateTime getProposedAt() { return proposedAt; }
	public String getCancelledBy() { return cancelledBy; }

	/** The candidate asks for another date. */
	public void requestReschedule(String reason, LocalDateTime proposedAt) {
		this.status = InterviewStatus.RESCHEDULE_REQUESTED;
		this.rescheduleReason = reason;
		this.proposedAt = proposedAt;
	}

	/** The recruiter set a new date: the request (if any) is answered. */
	public void clearRescheduleRequest() {
		this.rescheduleReason = null;
		this.proposedAt = null;
	}

	public void cancel(String by) {
		this.status = InterviewStatus.CANCELLED;
		this.cancelledBy = by;
	}

	public String getMeetingLink() { return meetingLink; }
	public void setMeetingLink(String meetingLink) { this.meetingLink = meetingLink; }

	public String getRecruiterKeycloakId() { return recruiterKeycloakId; }
	public void setRecruiterKeycloakId(String recruiterKeycloakId) { this.recruiterKeycloakId = recruiterKeycloakId; }
}
