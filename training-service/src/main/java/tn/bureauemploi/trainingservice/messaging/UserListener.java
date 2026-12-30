package tn.bureauemploi.trainingservice.messaging;

import java.io.IOException;
import java.util.UUID;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import tn.bureauemploi.trainingservice.service.AccountService;

/**
 * Listens to the two events of user-service (MS0):
 * "user.updated": a user changed their name, or the admin blocked the account or changed the role;
 * "user.deleted": the account no longer exists.
 */
@Component
public class UserListener {

	/** The fields we use. The others (email, username...) are ignored. */
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record UserEvent(UUID userId, String firstName, String lastName, String role, Boolean enabled) {
	}

	private final AccountService accounts;
	private final ObjectMapper json;

	public UserListener(AccountService accounts, ObjectMapper json) {
		this.accounts = accounts;
		this.json = json;
	}

	@RabbitListener(bindings = @QueueBinding(
			value = @Queue(name = "training.user-updated.queue", durable = "true"),
			exchange = @Exchange(name = "bureau.exchange", type = "topic"),
			key = "user.updated"))
	public void onUserUpdated(Message message) {
		UserEvent event = read(message);
		if (event.firstName() == null || event.lastName() == null) {
			throw new AmqpRejectAndDontRequeueException("firstName and lastName are required");
		}
		boolean trainerAccount = !Boolean.FALSE.equals(event.enabled())
				&& (event.role() == null || event.role().equals("FORMATEUR"));
		accounts.update(event.userId(), event.firstName(), event.lastName(), trainerAccount);
	}

	@RabbitListener(bindings = @QueueBinding(
			value = @Queue(name = "training.user-deleted.queue", durable = "true"),
			exchange = @Exchange(name = "bureau.exchange", type = "topic"),
			key = "user.deleted"))
	public void onUserDeleted(Message message) {
		accounts.delete(read(message).userId());
	}

	/** A message that can never be read is refused for good, not delivered again and again. */
	private UserEvent read(Message message) {
		try {
			UserEvent event = json.readValue(message.getBody(), UserEvent.class);
			if (event.userId() == null) {
				throw new AmqpRejectAndDontRequeueException("userId is required");
			}
			return event;
		} catch (IOException e) {
			throw new AmqpRejectAndDontRequeueException("The message is not valid JSON", e);
		}
	}
}
