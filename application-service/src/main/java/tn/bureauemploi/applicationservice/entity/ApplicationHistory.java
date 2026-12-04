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
 * One line of history each time the status of an application changes.
 * Application 1 <-> 0..* ApplicationHistory.
 */
@Entity
@Table(name = "application_history")
public class ApplicationHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** The application whose status changed (foreign key inside application_db). */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "application_id", nullable = false)
	private Application application;

	/** Previous status (null for the very first line, when the application is created). */
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "old_status", length = 30)
	private ApplicationStatus oldStatus;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "new_status", nullable = false, length = 30)
	private ApplicationStatus newStatus;

	/** Keycloak id of the user who made the change. */
	@Column(name = "changed_by", nullable = false, length = 100)
	private String changedBy;

	@Column(name = "changed_at", nullable = false)
	private LocalDateTime changedAt;

	/** Reason / comment (e.g. why the application was rejected). */
	@Column(name = "comment", length = 1000)
	private String comment;

	@PrePersist
	void onCreate() {
		if (changedAt == null) {
			changedAt = LocalDateTime.now();
		}
	}

	// ----- getters / setters -----

	public UUID getId() { return id; }

	public Application getApplication() { return application; }
	public void setApplication(Application application) { this.application = application; }

	public ApplicationStatus getOldStatus() { return oldStatus; }
	public void setOldStatus(ApplicationStatus oldStatus) { this.oldStatus = oldStatus; }

	public ApplicationStatus getNewStatus() { return newStatus; }
	public void setNewStatus(ApplicationStatus newStatus) { this.newStatus = newStatus; }

	public String getChangedBy() { return changedBy; }
	public void setChangedBy(String changedBy) { this.changedBy = changedBy; }

	public LocalDateTime getChangedAt() { return changedAt; }
	public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }

	public String getComment() { return comment; }
	public void setComment(String comment) { this.comment = comment; }
}
