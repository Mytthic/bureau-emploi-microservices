package tn.bureauemploi.trainingservice.messaging;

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
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.trainingservice.entity.OutboxEvent;
import tn.bureauemploi.trainingservice.repository.OutboxEventRepository;

/**
 * Every 5 seconds, sends the waiting events to RabbitMQ.
 * If RabbitMQ is down they stay in the table and are sent at a later run ("at least once" delivery).
 */
@Component
public class OutboxPublisher {

	private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

	private final OutboxEventRepository outbox;
	private final RabbitTemplate rabbitTemplate;

	public OutboxPublisher(OutboxEventRepository outbox, RabbitTemplate rabbitTemplate) {
		this.outbox = outbox;
		this.rabbitTemplate = rabbitTemplate;
	}

	@Scheduled(fixedDelayString = "${training.outbox.publish-interval-ms:5000}")
	@Transactional
	public void publishPending() {
		List<OutboxEvent> pending = outbox.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc();
		for (OutboxEvent event : pending) {
			try {
				rabbitTemplate.send(RabbitConfig.EXCHANGE, event.getRoutingKey(), toMessage(event));
				event.markPublished();
				log.info("Event {} sent to RabbitMQ ({})", event.getEventType(), event.getRoutingKey());
			} catch (AmqpException e) {
				event.markFailedAttempt();
				log.warn("RabbitMQ unavailable, event {} will be sent later: {}", event.getId(), e.getMessage());
				return;   // keep the order: stop here, retry at the next run
			}
		}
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
