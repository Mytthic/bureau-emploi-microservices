package tn.bureauemploi.applicationservice.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * A candidate applies to a job offer with one of their CVs.
 *
 * candidateId, jobOfferId and cvId come from OTHER services (MS1, MS2):
 * they are simple UUID references, there is NO foreign key between databases.
 *
 * Business rule: one application per candidate and per job offer
 * -> UNIQUE(candidate_id, job_offer_id), also in the SQL migration.
 */
@Entity
@Table(name = "applications",
		uniqueConstraints = @UniqueConstraint(name = "uk_applications_candidate_job",
				columnNames = {"candidate_id", "job_offer_id"}))
public class Application {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** The candidate (Keycloak user id = "sub" claim of the token). */
	@Column(name = "candidate_id", nullable = false)
	private UUID candidateId;

	/** Keycloak username of the candidate (e.g. "ahmed"), copied from the token when applying. */
	@Column(name = "candidate_username", length = 100)
	private String candidateUsername;

	/** Full name of the candidate (e.g. "Ahmed Candidat"), copied from the token when applying. */
	@Column(name = "candidate_name", length = 200)
	private String candidateName;

	/** The job offer in MS2 (job-service). */
	@Column(name = "job_offer_id", nullable = false)
	private UUID jobOfferId;

	/** The CV chosen by the candidate in MS1 (candidate-service). */
	@Column(name = "cv_id", nullable = false)
	private UUID cvId;

	/** Name of the PDF sent by the candidate (null when the application was sent with a CV id only). */
	@Column(name = "cv_file_name", length = 255)
	private String cvFileName;

	/** Frozen reference to the exact CV version that was submitted (never changes). */
	@Column(name = "submitted_cv_ref", nullable = false)
	private String submittedCvRef;

	/** Optional cover letter. */
	@Column(name = "cover_letter", length = 5000)
	private String coverLetter;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)   // stored as text ("SUBMITTED"), not as a DB enum type
	@Column(name = "status", nullable = false, length = 30)
	private ApplicationStatus status;

	@Column(name = "applied_at", nullable = false)
	private LocalDateTime appliedAt;

	/** true = an ADMIN put a warning: the recruiter no longer sees the application. */
	@Column(name = "warned", nullable = false)
	private boolean warned;

	/** Why the ADMIN put the warning (shown to the candidate). */
	@Column(name = "warning_reason", length = 1000)
	private String warningReason;

	@Column(name = "warned_at")
	private LocalDateTime warnedAt;

	/** Keycloak id of the ADMIN who put the warning. */
	@Column(name = "warned_by", length = 100)
	private String warnedBy;

	/** Fills the default values just before the first INSERT. */
	@PrePersist
	void onCreate() {
		if (appliedAt == null) {
			appliedAt = LocalDateTime.now();
		}
		if (status == null) {
			status = ApplicationStatus.SUBMITTED;
		}
	}

	// ----- getters / setters -----

	public UUID getId() { return id; }

	public UUID getCandidateId() { return candidateId; }
	public void setCandidateId(UUID candidateId) { this.candidateId = candidateId; }

	public String getCandidateUsername() { return candidateUsername; }
	public void setCandidateUsername(String candidateUsername) { this.candidateUsername = candidateUsername; }

	public String getCandidateName() { return candidateName; }
	public void setCandidateName(String candidateName) { this.candidateName = candidateName; }

	public UUID getJobOfferId() { return jobOfferId; }
	public void setJobOfferId(UUID jobOfferId) { this.jobOfferId = jobOfferId; }

	public UUID getCvId() { return cvId; }
	public void setCvId(UUID cvId) { this.cvId = cvId; }

	public String getCvFileName() { return cvFileName; }
	public void setCvFileName(String cvFileName) { this.cvFileName = cvFileName; }

	public String getSubmittedCvRef() { return submittedCvRef; }
	public void setSubmittedCvRef(String submittedCvRef) { this.submittedCvRef = submittedCvRef; }

	public String getCoverLetter() { return coverLetter; }
	public void setCoverLetter(String coverLetter) { this.coverLetter = coverLetter; }

	public ApplicationStatus getStatus() { return status; }
	public void setStatus(ApplicationStatus status) { this.status = status; }

	public LocalDateTime getAppliedAt() { return appliedAt; }
	public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }

	public boolean isWarned() { return warned; }
	public String getWarningReason() { return warningReason; }
	public LocalDateTime getWarnedAt() { return warnedAt; }
	public String getWarnedBy() { return warnedBy; }

	/** An ADMIN puts a warning on the application. */
	public void warn(String reason, String adminId) {
		this.warned = true;
		this.warningReason = reason;
		this.warnedAt = LocalDateTime.now();
		this.warnedBy = adminId;
	}

	/** The warning is lifted (by the ADMIN, or because the candidate corrected the application). */
	public void clearWarning() {
		this.warned = false;
		this.warningReason = null;
		this.warnedAt = null;
		this.warnedBy = null;
	}
}
