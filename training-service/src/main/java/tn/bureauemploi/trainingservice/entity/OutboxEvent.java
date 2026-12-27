package tn.bureauemploi.trainingservice.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One event waiting to be sent (or already sent) to RabbitMQ: transactional outbox pattern. */
@Entity
@Table(name = "outbox_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)   // for JPA
public class OutboxEvent {

	/** Also the RabbitMQ message id, so a consumer can ignore a duplicate. */
	@Id
	private UUID id;

	@Column(name = "aggregate_id", nullable = false)
	private UUID aggregateId;

	@Column(name = "event_type", nullable = false, length = 50)
	private String eventType;

	@Column(name = "routing_key", nullable = false, length = 100)
	private String routingKey;

	@Column(nullable = false, length = 4000)
	private String payload;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "published_at")
	private LocalDateTime publishedAt;

	@Column(nullable = false)
	private int attempts;

	public OutboxEvent(UUID id, UUID aggregateId, String eventType, String routingKey, String payload,
			LocalDateTime createdAt) {
		this.id = id;
		this.aggregateId = aggregateId;
		this.eventType = eventType;
		this.routingKey = routingKey;
		this.payload = payload;
		this.createdAt = createdAt;
	}

	public void markPublished() {
		this.publishedAt = LocalDateTime.now();
	}

	public void markFailedAttempt() {
		this.attempts++;
	}
}
