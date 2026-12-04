package tn.bureauemploi.applicationservice.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One event waiting to be (or already) sent to RabbitMQ: transactional outbox pattern.
 * Written in the same transaction as the business change, sent later by OutboxPublisher.
 */
@Entity
@Table(name = "outbox_events")
public class OutboxEvent {

	/** Also used as the RabbitMQ message id, so a consumer can ignore a duplicate. */
	@Id
	private UUID id;

	@Column(name = "aggregate_id", nullable = false)
	private UUID aggregateId;

	@Column(name = "event_type", nullable = false, length = 50)
	private String eventType;

	@Column(name = "routing_key", nullable = false, length = 100)
	private String routingKey;

	@Column(name = "payload", nullable = false, length = 4000)
	private String payload;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "published_at")
	private LocalDateTime publishedAt;

	@Column(name = "attempts", nullable = false)
	private int attempts;

	protected OutboxEvent() {
		// for JPA
	}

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

	public UUID getId() { return id; }
	public UUID getAggregateId() { return aggregateId; }
	public String getEventType() { return eventType; }
	public String getRoutingKey() { return routingKey; }
	public String getPayload() { return payload; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public LocalDateTime getPublishedAt() { return publishedAt; }
	public int getAttempts() { return attempts; }
}
