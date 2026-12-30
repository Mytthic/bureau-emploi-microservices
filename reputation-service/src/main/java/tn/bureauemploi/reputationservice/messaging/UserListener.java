package tn.bureauemploi.reputationservice.messaging;

import java.util.UUID;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.repository.CandidateRecommendationRepository;
import tn.bureauemploi.reputationservice.repository.CompanyReviewRepository;
import tn.bureauemploi.reputationservice.repository.MediationAgentRepository;

/**
 * Listens to the two events of user-service (MS0). All the services receive the events of every user.
 *   "user.updated": the name is changed in one place only ("My profile") and copied here. An agent
 *                   who is blocked or changes role can no longer receive cases;
 *   "user.deleted": the agent stays for the history (who did what), and their name disappears from the
 *                   recommendations they wrote.
 */
@Component
public class UserListener {

	/** The fields we use. The others (email...) are ignored. */
	public record UserEvent(UUID userId, String firstName, String lastName, String role, Boolean enabled) {
	}

	private final MediationAgentRepository agents;
	private final CandidateRecommendationRepository recommendations;
	private final CompanyReviewRepository reviews;

	public UserListener(MediationAgentRepository agents, CandidateRecommendationRepository recommendations,
			CompanyReviewRepository reviews) {
		this.agents = agents;
		this.recommendations = recommendations;
		this.reviews = reviews;
	}

	@RabbitListener(bindings = @QueueBinding(
			value = @Queue(name = "reputation.user-updated.queue", durable = "true"),
			exchange = @Exchange(name = "bureau.exchange", type = "topic"),
			key = "user.updated"))
	@Transactional
	public void onUserUpdated(UserEvent event) {
		if (event.userId() == null || event.firstName() == null || event.lastName() == null) {
			throw new AmqpRejectAndDontRequeueException("userId, firstName and lastName are required");
		}
		agents.findByKeycloakUserId(event.userId()).ifPresent(agent -> {
			agent.setFirstName(event.firstName());
			agent.setLastName(event.lastName());
			agent.setAccountActive(!Boolean.FALSE.equals(event.enabled())
					&& (event.role() == null || event.role().equals("AGENT_MEDIATION")));
		});
		signTexts(event.userId(), event.firstName() + " " + event.lastName());
	}

	@RabbitListener(bindings = @QueueBinding(
			value = @Queue(name = "reputation.user-deleted.queue", durable = "true"),
			exchange = @Exchange(name = "bureau.exchange", type = "topic"),
			key = "user.deleted"))
	@Transactional
	public void onUserDeleted(UserEvent event) {
		if (event.userId() == null) {
			throw new AmqpRejectAndDontRequeueException("userId is required");
		}
		agents.findByKeycloakUserId(event.userId()).ifPresent(agent -> agent.setAccountActive(false));
		signTexts(event.userId(), "Former user");
	}

	private void signTexts(UUID authorId, String name) {
		recommendations.findByAuthorKeycloakIdOrderByCreatedAtDesc(authorId).forEach(r -> r.setAuthorName(name));
		reviews.findByAuthorKeycloakIdOrderByCreatedAtDesc(authorId).forEach(r -> r.setAuthorName(name));
	}
}
