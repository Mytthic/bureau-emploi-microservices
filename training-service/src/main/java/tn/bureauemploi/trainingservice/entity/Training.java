package tn.bureauemploi.trainingservice.entity;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import org.hibernate.annotations.BatchSize;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
import lombok.Getter;
import lombok.Setter;
import tn.bureauemploi.trainingservice.enums.TrainingStatus;

/** A training of the catalogue, created by one trainer. */
@Entity
@Table(name = "training")
@Getter
@Setter
public class Training {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** Trainer 1 <-> 0..* Training */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "trainer_id", nullable = false, updatable = false)
	private Trainer trainer;

	@Column(nullable = false, length = 150)
	private String title;

	@Column(nullable = false, length = 4000)
	private String description;

	@Column(nullable = false, length = 100)
	private String category;

	@Column(name = "duration_hours", nullable = false)
	private int durationHours;

	@Column(length = 1000)
	private String prerequisites;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TrainingStatus status = TrainingStatus.DRAFT;

	/** Why the admin refused the last version. Null once the trainer submits it again. */
	@Column(name = "rejection_reason", length = 500)
	private String rejectionReason;

	/** Was in the catalogue before the last edit: the approval puts it back there directly. */
	@Column(name = "already_published", nullable = false)
	private boolean alreadyPublished;

	/** What the candidate learns, e.g. "Java", "Docker". */
	@ElementCollection
	@CollectionTable(name = "training_skill", joinColumns = @JoinColumn(name = "training_id"))
	@Column(name = "skill", nullable = false, length = 100)
	@BatchSize(size = 50)
	private Set<String> skills = new TreeSet<>();

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();
}
