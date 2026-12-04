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
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * The evaluation written by the recruiter after an interview.
 * Interview 1 <-> 0..1 InterviewEvaluation: at most ONE evaluation per interview
 * (interview_id is UNIQUE in the table). Score between 0 and 100.
 */
@Entity
@Table(name = "interview_evaluations")
public class InterviewEvaluation {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "interview_id", nullable = false, unique = true)
	private Interview interview;

	/** 0 to 100 (also checked in the database and by validation on the DTO). */
	@Column(name = "score", nullable = false)
	private Integer score;

	@Column(name = "feedback", length = 5000)
	private String feedback;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "recommendation", nullable = false, length = 30)
	private Recommendation recommendation;

	/** Keycloak id of the recruiter who wrote the evaluation. */
	@Column(name = "evaluator_keycloak_id", nullable = false, length = 100)
	private String evaluatorKeycloakId;

	@Column(name = "evaluated_at", nullable = false)
	private LocalDateTime evaluatedAt;

	@PrePersist
	void onCreate() {
		if (evaluatedAt == null) {
			evaluatedAt = LocalDateTime.now();
		}
	}

	// ----- getters / setters -----

	public UUID getId() { return id; }

	public Interview getInterview() { return interview; }
	public void setInterview(Interview interview) { this.interview = interview; }

	public Integer getScore() { return score; }
	public void setScore(Integer score) { this.score = score; }

	public String getFeedback() { return feedback; }
	public void setFeedback(String feedback) { this.feedback = feedback; }

	public Recommendation getRecommendation() { return recommendation; }
	public void setRecommendation(Recommendation recommendation) { this.recommendation = recommendation; }

	public String getEvaluatorKeycloakId() { return evaluatorKeycloakId; }
	public void setEvaluatorKeycloakId(String evaluatorKeycloakId) { this.evaluatorKeycloakId = evaluatorKeycloakId; }

	public LocalDateTime getEvaluatedAt() { return evaluatedAt; }
	public void setEvaluatedAt(LocalDateTime evaluatedAt) { this.evaluatedAt = evaluatedAt; }
}
