package tn.bureauemploi.jobservice.messaging;

import java.util.UUID;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import tn.bureauemploi.jobservice.service.JobService;

/**
 * Listens to "user.deleted", sent by user-service (MS0) when the admin deletes an account.
 * The published offers of a deleted recruiter are closed. The company and the offers are kept for the history.
 */
@Component
public class UserDeletedListener {

	public record UserDeletedEvent(UUID userId) {
	}

	private final JobService jobService;

	public UserDeletedListener(JobService jobService) {
		this.jobService = jobService;
	}

	@RabbitListener(bindings = @QueueBinding(
			value = @Queue(name = "job.user-deleted.queue", durable = "true"),
			exchange = @Exchange(name = "bureau.exchange", type = "topic"),
			key = "user.deleted"))
	public void onUserDeleted(UserDeletedEvent event) {
		if (event.userId() == null) {
			throw new AmqpRejectAndDontRequeueException("userId is required");
		}
		jobService.closeOffersOfDeletedUser(event.userId());
	}
}
