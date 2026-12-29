package tn.bureauemploi.jobservice.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "job_offer_history")
public class JobOfferHistory {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	@Enumerated(EnumType.STRING)
	private JobOfferStatus oldStatus;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private JobOfferStatus newStatus;
	@Column(nullable = false)
	private UUID changedBy;
	@Column(nullable = false)
	private Instant changedAt = Instant.now();
	private String reason;
	@ManyToOne(optional = false)
	@JoinColumn(name = "job_offer_id")
	private JobOffer jobOffer;

	public UUID getId() { return id; }
	public void setId(UUID id) { this.id = id; }
	public JobOfferStatus getOldStatus() { return oldStatus; }
	public void setOldStatus(JobOfferStatus oldStatus) { this.oldStatus = oldStatus; }
	public JobOfferStatus getNewStatus() { return newStatus; }
	public void setNewStatus(JobOfferStatus newStatus) { this.newStatus = newStatus; }
	public UUID getChangedBy() { return changedBy; }
	public void setChangedBy(UUID changedBy) { this.changedBy = changedBy; }
	public Instant getChangedAt() { return changedAt; }
	public void setChangedAt(Instant changedAt) { this.changedAt = changedAt; }
	public String getReason() { return reason; }
	public void setReason(String reason) { this.reason = reason; }
	public JobOffer getJobOffer() { return jobOffer; }
	public void setJobOffer(JobOffer jobOffer) { this.jobOffer = jobOffer; }
}
