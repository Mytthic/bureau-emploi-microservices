package tn.bureauemploi.jobservice.messaging;

import java.util.UUID;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.jobservice.repository.RecruiterRepository;

/**
 * Listens to "user.updated", sent by user-service (MS0) when a user changes their account.
 * The name is changed in one place only ("My profile") and copied here. The offers of a blocked or deactivated
 * account, or of one that is no longer a recruiter, are hidden; they come back when the admin activates it.
 * A user without a recruiter here is ignored: all the services receive the event of every user.
 */
@Component
public class UserUpdatedListener {

	/** The fields we use. The others (email, username...) are ignored. */
	public record UserUpdatedEvent(UUID userId, String firstName, String lastName, String role, Boolean enabled) {
	}

	private final RecruiterRepository recruiters;

	public UserUpdatedListener(RecruiterRepository recruiters) {
		this.recruiters = recruiters;
	}

	@RabbitListener(bindings = @QueueBinding(
			value = @Queue(name = "job.user-updated.queue", durable = "true"),
			exchange = @Exchange(name = "bureau.exchange", type = "topic"),
			key = "user.updated"))
	@Transactional
	public void onUserUpdated(UserUpdatedEvent event) {
		if (event.userId() == null || event.firstName() == null || event.lastName() == null) {
			throw new AmqpRejectAndDontRequeueException("userId, firstName and lastName are required");
		}
		recruiters.findByKeycloakUserId(event.userId()).ifPresent(recruiter -> {
			recruiter.setFirstName(event.firstName());
			recruiter.setLastName(event.lastName());
			boolean blocked = Boolean.FALSE.equals(event.enabled());
			boolean stillRecruiter = event.role() == null || event.role().equals("RECRUTEUR");
			recruiter.setAccountActive(!blocked && stillRecruiter);
		});
	}
}
