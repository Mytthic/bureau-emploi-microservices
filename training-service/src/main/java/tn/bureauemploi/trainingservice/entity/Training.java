package tn.bureauemploi.trainingservice.entity;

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

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();
}
