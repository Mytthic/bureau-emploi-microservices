package tn.bureauemploi.reputationservice.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.entity.CandidateRecommendation;
import tn.bureauemploi.reputationservice.entity.MediationAgent;
import tn.bureauemploi.reputationservice.messaging.UserListener.UserEvent;
import tn.bureauemploi.reputationservice.repository.CandidateRecommendationRepository;
import tn.bureauemploi.reputationservice.repository.MediationAgentRepository;

/** The listener is called directly: no RabbitMQ needed. */
@SpringBootTest
@Transactional
class UserListenerTest {

	@Autowired UserListener listener;
	@Autowired MediationAgentRepository agents;
	@Autowired CandidateRecommendationRepository recommendations;

	@Test
	void theNewNameIsCopied() {
		UUID user = UUID.randomUUID();
		MediationAgent agent = new MediationAgent();
		agent.setKeycloakUserId(user);
		agent.setFirstName("Old");
		agent.setLastName("Name");
		agents.saveAndFlush(agent);

		listener.onUserUpdated(new UserEvent(user, "Amal", "Trabelsi", "AGENT_MEDIATION", true));

		assertThat(agents.findByKeycloakUserId(user)).get()
				.satisfies(saved -> assertThat(saved.getFirstName() + " " + saved.getLastName()).isEqualTo("Amal Trabelsi"));
	}

	@Test
	void aUserWithoutProfileHereIsIgnored() {
		long before = agents.count();
		listener.onUserUpdated(new UserEvent(UUID.randomUUID(), "Amal", "Trabelsi", "AGENT_MEDIATION", true));
		assertThat(agents.count()).isEqualTo(before);
	}

	@Test
	void anIncompleteMessageIsRefusedAndNotRetried() {
		assertThatThrownBy(() -> listener.onUserUpdated(new UserEvent(null, "A", "B", null, null)))
				.isInstanceOf(AmqpRejectAndDontRequeueException.class);
	}

	@Test
	void anAgentWithoutAccountCannotReceiveCases() {
		UUID user = UUID.randomUUID();
		MediationAgent agent = new MediationAgent();
		agent.setKeycloakUserId(user);
		agent.setFirstName("Nadia");
		agent.setLastName("B");
		agents.saveAndFlush(agent);

		listener.onUserUpdated(new UserEvent(user, "Nadia", "B", "AGENT_MEDIATION", false));   // blocked
		assertThat(agent.isAccountActive()).isFalse();
		listener.onUserUpdated(new UserEvent(user, "Nadia", "B", "AGENT_MEDIATION", true));
		assertThat(agent.isAccountActive()).isTrue();
		listener.onUserUpdated(new UserEvent(user, "Nadia", "B", "CANDIDAT", true));           // other role
		assertThat(agent.isAccountActive()).isFalse();
		listener.onUserDeleted(new UserEvent(user, "Nadia", "B", "CANDIDAT", true));
		assertThat(agent.isAccountActive()).isFalse();
		assertThat(agents.findByKeycloakUserId(user)).isPresent();   // kept for the history
	}

	@Test
	void theNameOnTheRecommendationsFollowsTheAccount() {
		UUID sarah = UUID.randomUUID();
		CandidateRecommendation r = new CandidateRecommendation();
		r.setCandidateId(UUID.randomUUID());
		r.setAuthorKeycloakId(sarah);
		r.setAuthorName("Sarah R");
		r.setProfessionalRelationship("Manager");
		r.setContent("Reliable");
		recommendations.saveAndFlush(r);

		listener.onUserUpdated(new UserEvent(sarah, "Sarah", "Trabelsi", "RECRUTEUR", true));
		assertThat(r.getAuthorName()).isEqualTo("Sarah Trabelsi");
		listener.onUserDeleted(new UserEvent(sarah, "Sarah", "Trabelsi", "RECRUTEUR", true));
		assertThat(r.getAuthorName()).isEqualTo("Former user");
	}
}
