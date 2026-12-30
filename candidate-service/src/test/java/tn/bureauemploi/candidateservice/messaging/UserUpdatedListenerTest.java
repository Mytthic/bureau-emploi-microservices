package tn.bureauemploi.candidateservice.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.candidateservice.entity.Candidate;
import tn.bureauemploi.candidateservice.messaging.UserUpdatedListener.UserUpdatedEvent;
import tn.bureauemploi.candidateservice.repository.CandidateRepository;

/** The listener is called directly: no RabbitMQ needed. */
@SpringBootTest
@Transactional
class UserUpdatedListenerTest {

	@Autowired UserUpdatedListener listener;
	@Autowired CandidateRepository candidates;

	@Test
	void theNewNameIsCopied() {
		UUID user = UUID.randomUUID();
		Candidate candidat = new Candidate();
		candidat.setKeycloakUserId(user);
		candidat.setFirstName("Old");
		candidat.setLastName("Name");
		candidates.saveAndFlush(candidat);

		listener.onUserUpdated(new UserUpdatedEvent(user, "Amal", "Trabelsi", "CANDIDAT", true));

		assertThat(candidates.findByKeycloakUserId(user)).get()
				.satisfies(saved -> assertThat(saved.getFirstName() + " " + saved.getLastName()).isEqualTo("Amal Trabelsi"));
	}

	@Test
	void aBlockedAccountLeavesTheDirectoryAndComesBack() {
		UUID user = UUID.randomUUID();
		Candidate candidat = new Candidate();
		candidat.setKeycloakUserId(user);
		candidat.setFirstName("Amal");
		candidat.setLastName("Trabelsi");
		candidates.saveAndFlush(candidat);

		listener.onUserUpdated(new UserUpdatedEvent(user, "Amal", "Trabelsi", "CANDIDAT", false));
		assertThat(candidates.findByAccountActiveTrueOrderByLastNameAscFirstNameAsc()).doesNotContain(candidat);

		listener.onUserUpdated(new UserUpdatedEvent(user, "Amal", "Trabelsi", "CANDIDAT", true));
		assertThat(candidates.findByAccountActiveTrueOrderByLastNameAscFirstNameAsc()).contains(candidat);

		listener.onUserUpdated(new UserUpdatedEvent(user, "Amal", "Trabelsi", "RECRUTEUR", true));
		assertThat(candidates.findByAccountActiveTrueOrderByLastNameAscFirstNameAsc()).doesNotContain(candidat);
	}

	@Test
	void aUserWithoutProfileHereIsIgnored() {
		long before = candidates.count();
		listener.onUserUpdated(new UserUpdatedEvent(UUID.randomUUID(), "Amal", "Trabelsi", "CANDIDAT", true));
		assertThat(candidates.count()).isEqualTo(before);
	}

	@Test
	void anIncompleteMessageIsRefusedAndNotRetried() {
		assertThatThrownBy(() -> listener.onUserUpdated(new UserUpdatedEvent(null, "A", "B", null, null)))
				.isInstanceOf(AmqpRejectAndDontRequeueException.class);
	}
}
