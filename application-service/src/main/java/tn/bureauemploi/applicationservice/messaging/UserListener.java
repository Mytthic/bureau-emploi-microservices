package tn.bureauemploi.applicationservice.messaging;

import java.util.UUID;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import tn.bureauemploi.applicationservice.service.ApplicationService;

/**
 * Listens to user-service (MS0). All the services receive the event of every user:
 * a user without an application is simply ignored.
 */
@Component
public class UserListener {

	/** The fields we use. The others (email, role...) are ignored. */
	public record UserEvent(UUID userId, String username, String firstName, String lastName) {
	}

	private final ApplicationService applicationService;

	public UserListener(ApplicationService applicationService) {
		this.applicationService = applicationService;
	}

	@RabbitListener(bindings = @QueueBinding(
			value = @Queue(name = "application.user-updated.queue", durable = "true"),
			exchange = @Exchange(name = "${ms3.messaging.exchange:bureau.exchange}", type = "topic"),
			key = "user.updated"))
	public void onUserUpdated(UserEvent event) {
		if (event.userId() == null || event.firstName() == null || event.lastName() == null) {
			throw new AmqpRejectAndDontRequeueException("userId, firstName and lastName are required");
		}
		applicationService.renameCandidate(event.userId(), event.username(),
				event.firstName() + " " + event.lastName());
	}

	@RabbitListener(bindings = @QueueBinding(
			value = @Queue(name = "application.user-deleted.queue", durable = "true"),
			exchange = @Exchange(name = "${ms3.messaging.exchange:bureau.exchange}", type = "topic"),
			key = "user.deleted"))
	public void onUserDeleted(UserEvent event) {
		if (event.userId() == null) {
			throw new AmqpRejectAndDontRequeueException("userId is required");
		}
		applicationService.deleteAllOf(event.userId());
	}
}
