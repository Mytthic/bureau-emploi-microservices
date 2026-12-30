package tn.bureauemploi.jobservice.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.jobservice.entity.Recruiter;
import tn.bureauemploi.jobservice.messaging.UserUpdatedListener.UserUpdatedEvent;
import tn.bureauemploi.jobservice.repository.RecruiterRepository;

/** The listener is called directly: no RabbitMQ needed. */
@SpringBootTest
@Transactional
class UserUpdatedListenerTest {

	@Autowired UserUpdatedListener listener;
	@Autowired RecruiterRepository recruiters;

	@Test
	void theNewNameAndTheBlockingAreCopied() {
		UUID user = UUID.randomUUID();
		Recruiter recruiter = new Recruiter();
		recruiter.setKeycloakUserId(user);
		recruiter.setFirstName("Old");
		recruiter.setLastName("Name");
		recruiter.setCompanyName("Test company");
		recruiter.setRegistrationNumber("RC-" + user);
		recruiter.setCompanySector("IT");
		recruiter.setAddress("Tunis");
		recruiters.saveAndFlush(recruiter);

		listener.onUserUpdated(new UserUpdatedEvent(user, "Amal", "Trabelsi", "RECRUTEUR", true));

		assertThat(recruiters.findByKeycloakUserId(user)).get()
				.satisfies(saved -> assertThat(saved.getFirstName() + " " + saved.getLastName()).isEqualTo("Amal Trabelsi"));

		listener.onUserUpdated(new UserUpdatedEvent(user, "Amal", "Trabelsi", "RECRUTEUR", false));
		assertThat(recruiters.findByKeycloakUserId(user)).get().matches(saved -> !saved.isAccountActive());
		listener.onUserUpdated(new UserUpdatedEvent(user, "Amal", "Trabelsi", "RECRUTEUR", true));
		assertThat(recruiters.findByKeycloakUserId(user)).get().matches(Recruiter::isAccountActive);
	}

	@Test
	void aUserWithoutProfileHereIsIgnored() {
		long before = recruiters.count();
		listener.onUserUpdated(new UserUpdatedEvent(UUID.randomUUID(), "Amal", "Trabelsi", "RECRUTEUR", true));
		assertThat(recruiters.count()).isEqualTo(before);
	}

	@Test
	void anIncompleteMessageIsRefusedAndNotRetried() {
		assertThatThrownBy(() -> listener.onUserUpdated(new UserUpdatedEvent(null, "A", "B", null, null)))
				.isInstanceOf(AmqpRejectAndDontRequeueException.class);
	}
}
