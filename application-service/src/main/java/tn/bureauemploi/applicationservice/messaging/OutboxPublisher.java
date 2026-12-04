package tn.bureauemploi.applicationservice.messaging;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import tn.bureauemploi.applicationservice.entity.OutboxEvent;
import tn.bureauemploi.applicationservice.repository.OutboxEventRepository;

/**
 * Sends the outbox events to RabbitMQ every few seconds (ms3.outbox.publish-interval-ms, default 5000).
 *
 * If RabbitMQ is down, the events stay in the table (published_at = NULL) and are sent
 * at the next run: nothing is lost ("at least once" delivery; consumers can use the
 * message id = eventId to ignore a duplicate).
 *
 * The transaction is opened with a TransactionTemplate, NOT with @Transactional: scheduledRun() calls
 * publishPending() inside the same class, and Spring ignores @Transactional on such internal calls
 * (self-invocation). Without a transaction, "published_at" was never saved and the events were sent again
 * every 5 seconds.
 */
@Component
public class OutboxPublisher {

	private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

	private final OutboxEventRepository outboxRepository;
	private final RabbitTemplate rabbitTemplate;
	private final MessagingProperties props;
	private final TransactionTemplate transactionTemplate;

	public OutboxPublisher(OutboxEventRepository outboxRepository, RabbitTemplate rabbitTemplate,
			MessagingProperties props, TransactionTemplate transactionTemplate) {
		this.outboxRepository = outboxRepository;
		this.rabbitTemplate = rabbitTemplate;
		this.props = props;
		this.transactionTemplate = transactionTemplate;
	}

	@Scheduled(fixedDelayString = "${ms3.outbox.publish-interval-ms:5000}")
	public void scheduledRun() {
		publishPending();
	}

	/** Sends the pending events, oldest first, in ONE transaction. Returns how many were sent. */
	public int publishPending() {
		Integer sent = transactionTemplate.execute(status -> sendBatch());
		return sent == null ? 0 : sent;
	}

	/** Runs inside the transaction: the entities are managed, so markPublished() is saved at commit. */
	private int sendBatch() {
		List<OutboxEvent> pending = outboxRepository.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc();
		int sent = 0;
		for (OutboxEvent event : pending) {
			try {
				rabbitTemplate.send(props.exchange(), event.getRoutingKey(), toMessage(event));
				event.markPublished();
				sent++;
				log.info("Event {} sent to RabbitMQ ({} / {})", event.getEventType(), props.exchange(), event.getRoutingKey());
			} catch (AmqpException e) {
				event.markFailedAttempt();
				log.warn("RabbitMQ unavailable, event {} will be retried later: {}", event.getId(), e.getMessage());
				break;   // keep the order: stop here, retry at the next run
			}
		}
		return sent;
	}

	private static Message toMessage(OutboxEvent event) {
		return MessageBuilder.withBody(event.getPayload().getBytes(StandardCharsets.UTF_8))
				.setContentType(MessageProperties.CONTENT_TYPE_JSON)
				.setContentEncoding(StandardCharsets.UTF_8.name())
				.setMessageId(event.getId().toString())
				.setType(event.getEventType())
				.setDeliveryMode(MessageDeliveryMode.PERSISTENT)
				.build();
	}
}
