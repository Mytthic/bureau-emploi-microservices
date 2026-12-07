package tn.bureauemploi.reputationservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import tn.bureauemploi.reputationservice.messaging.event.ApplicationAcceptedEvent;
import tn.bureauemploi.reputationservice.service.FollowUpService;

/**
 * Listens to "application.accepted" (sent by MS3) and opens a follow-up automatically
 * (status PENDING_CONFIRMATION: Nadia still has to confirm the real hire).
 *
 * Asynchronous: MS3 doesn't wait for us, and if MS5 is down the message waits in the queue.
 */
@Component
public class ApplicationAcceptedListener {

	private static final Logger log = LoggerFactory.getLogger(ApplicationAcceptedListener.class);

	private final FollowUpService followUpService;

	public ApplicationAcceptedListener(FollowUpService followUpService) {
		this.followUpService = followUpService;
	}

	@RabbitListener(queues = RabbitConfig.APPLICATION_ACCEPTED_QUEUE)
	public void onApplicationAccepted(ApplicationAcceptedEvent event) {
		if (event.applicationId() == null || event.candidateId() == null || event.recruiterId() == null) {
			// invalid message: don't retry forever, send it to the dead-letter queue
			log.warn("Invalid ApplicationAccepted event, sent to the DLQ: {}", event);
			throw new AmqpRejectAndDontRequeueException("applicationId, candidateId and recruiterId are required");
		}
		followUpService.openFromAcceptedApplication(event.applicationId(), event.candidateId(), event.recruiterId())
				.ifPresentOrElse(
						f -> log.info("Follow-up {} opened for application {}", f.id(), event.applicationId()),
						() -> log.info("Duplicate event ignored: follow-up already exists for application {}",
								event.applicationId()));
	}
}
