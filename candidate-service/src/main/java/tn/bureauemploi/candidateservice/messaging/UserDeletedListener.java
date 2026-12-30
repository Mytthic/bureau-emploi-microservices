package tn.bureauemploi.candidateservice.messaging;

import java.util.UUID;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import tn.bureauemploi.candidateservice.service.CandidateService;

/**
 * Listens to "user.deleted", sent by user-service (MS0) when the admin deletes an account.
 * The dossier of the candidate (phone, CV files, diplomas...) is erased.
 */
@Component
public class UserDeletedListener {

	public record UserDeletedEvent(UUID userId) {
	}

	private final CandidateService candidateService;

	public UserDeletedListener(CandidateService candidateService) {
		this.candidateService = candidateService;
	}

	@RabbitListener(bindings = @QueueBinding(
			value = @Queue(name = "candidate.user-deleted.queue", durable = "true"),
			exchange = @Exchange(name = "bureau.exchange", type = "topic"),
			key = "user.deleted"))
	public void onUserDeleted(UserDeletedEvent event) {
		if (event.userId() == null) {
			throw new AmqpRejectAndDontRequeueException("userId is required");
		}
		candidateService.eraseDossier(event.userId());
	}
}
