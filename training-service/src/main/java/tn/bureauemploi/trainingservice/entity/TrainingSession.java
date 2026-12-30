package tn.bureauemploi.trainingservice.entity;

import java.time.LocalDate;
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
import tn.bureauemploi.trainingservice.enums.SessionMode;
import tn.bureauemploi.trainingservice.enums.SessionStatus;

/** One planned run of a training: dates, place, number of seats, and the trainer who runs it. */
@Entity
@Table(name = "training_session")
@Getter
@Setter
public class TrainingSession {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** Training 1 <-> 0..* TrainingSession */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "training_id", nullable = false, updatable = false)
	private Training training;

	/** Trainer 1 <-> 0..* TrainingSession */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "trainer_id", nullable = false)
	private Trainer trainer;

	@Column(name = "start_date", nullable = false)
	private LocalDate startDate;

	@Column(name = "end_date", nullable = false)
	private LocalDate endDate;

	@Column(nullable = false)
	private int capacity;

	/** The place. Public, so never the link of the meeting. */
	@Column(length = 255)
	private String location;

	/** ONLINE and HYBRID: only the enrolled candidates, the trainer and the admin see it. */
	@Column(name = "meeting_link", length = 500)
	private String meetingLink;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private SessionMode mode;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private SessionStatus status = SessionStatus.SCHEDULED;
}
