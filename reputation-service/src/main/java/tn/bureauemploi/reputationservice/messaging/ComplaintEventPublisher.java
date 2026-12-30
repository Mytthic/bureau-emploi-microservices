package tn.bureauemploi.reputationservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import tn.bureauemploi.reputationservice.messaging.event.ComplaintOpenedEvent;
import tn.bureauemploi.reputationservice.messaging.event.ComplaintRequestSubmittedEvent;
import tn.bureauemploi.reputationservice.messaging.event.ReputationEvent;

/**
 * Sends the events of this service to RabbitMQ: "complaint.opened", "review.published"... (list in EVENTS.md).
 *
 * AFTER_COMMIT: the message is sent only once the complaint (or the request) is really saved in the database.
 * (If the transaction fails, no "ghost" event is sent.)
 *
 * Limit (good question for the defense): if RabbitMQ is down at that moment, the event is lost
 * (we only log it). The "transactional outbox" pattern fixes this: save the event in a table
 * in the same transaction, and a scheduled job sends it later. -> possible improvement.
 */
@Component
public class ComplaintEventPublisher {

	private static final Logger log = LoggerFactory.getLogger(ComplaintEventPublisher.class);

	private final RabbitTemplate rabbitTemplate;

	public ComplaintEventPublisher(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onComplaintOpened(ComplaintOpenedEvent event) {
		try {
			rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.COMPLAINT_OPENED_KEY, event);
			log.info("ComplaintOpened sent for complaint {}", event.complaintId());
		} catch (AmqpException e) {
			log.error("Could not send ComplaintOpened for complaint {} (an outbox would retry it)",
					event.complaintId(), e);
		}
	}

	/** A decision on a request, a review, a recommendation... */
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onReputationEvent(ReputationEvent event) {
		try {
			rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, event.routingKey(), event);
			log.info("{} sent", event.eventType());
		} catch (AmqpException e) {
			log.error("Could not send {} for {}", event.eventType(), event.subjectId(), e);
		}
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onRequestSubmitted(ComplaintRequestSubmittedEvent event) {
		try {
			rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.COMPLAINT_REQUEST_SUBMITTED_KEY, event);
			log.info("ComplaintRequestSubmitted sent for request {}", event.requestId());
		} catch (AmqpException e) {
			log.error("Could not send ComplaintRequestSubmitted for request {}", event.requestId(), e);
		}
	}
}
