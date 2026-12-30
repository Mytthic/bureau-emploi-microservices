package tn.bureauemploi.jobservice.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.jobservice.entity.JobOffer;
import tn.bureauemploi.jobservice.entity.JobOfferStatus;
import tn.bureauemploi.jobservice.entity.Recruiter;
import tn.bureauemploi.jobservice.messaging.UserDeletedListener.UserDeletedEvent;
import tn.bureauemploi.jobservice.repository.JobCategoryRepository;
import tn.bureauemploi.jobservice.repository.JobOfferRepository;
import tn.bureauemploi.jobservice.repository.RecruiterRepository;

/** The listener is called directly: no RabbitMQ needed. */
@SpringBootTest
@Transactional
class UserDeletedListenerTest {

	@MockitoBean RabbitTemplate rabbitTemplate;
	@Autowired UserDeletedListener listener;
	@Autowired RecruiterRepository recruiters;
	@Autowired JobCategoryRepository categories;
	@Autowired JobOfferRepository offers;

	@Test
	void onlyThePublishedOffersOfTheDeletedRecruiterAreClosed() {
		Recruiter leila = recruiter();
		JobOffer published = offer(leila, JobOfferStatus.PUBLISHED);
		JobOffer draft = offer(leila, JobOfferStatus.DRAFT);
		JobOffer other = offer(recruiter(), JobOfferStatus.PUBLISHED);

		listener.onUserDeleted(new UserDeletedEvent(leila.getKeycloakUserId()));
		listener.onUserDeleted(new UserDeletedEvent(leila.getKeycloakUserId()));   // same event twice

		assertThat(published.getStatus()).isEqualTo(JobOfferStatus.CLOSED);
		assertThat(draft.getStatus()).isEqualTo(JobOfferStatus.DRAFT);
		assertThat(other.getStatus()).isEqualTo(JobOfferStatus.PUBLISHED);
		verify(rabbitTemplate, times(1)).convertAndSend(any(String.class), eq("job.offer.closed"), any(Object.class));
	}

	@Test
	void anotherUserIsIgnoredAndAnEmptyMessageIsRefused() {
		listener.onUserDeleted(new UserDeletedEvent(UUID.randomUUID()));
		assertThatThrownBy(() -> listener.onUserDeleted(new UserDeletedEvent(null)))
				.isInstanceOf(AmqpRejectAndDontRequeueException.class);
	}

	private Recruiter recruiter() {
		Recruiter recruiter = new Recruiter();
		recruiter.setKeycloakUserId(UUID.randomUUID());
		recruiter.setFirstName("Leila");
		recruiter.setLastName("Haddad");
		recruiter.setCompanyName("Mansour Tech");
		recruiter.setRegistrationNumber(UUID.randomUUID().toString());
		recruiter.setCompanySector("IT");
		recruiter.setAddress("Tunis");
		return recruiters.save(recruiter);
	}

	private JobOffer offer(Recruiter recruiter, JobOfferStatus status) {
		JobOffer offer = new JobOffer();
		offer.setTitle("Web developer");
		offer.setDescription("test");
		offer.setLocation("Tunis");
		offer.setContractType("CDI");
		offer.setStatus(status);
		offer.setRecruiter(recruiter);
		offer.setCategory(categories.findAll().get(0));
		return offers.saveAndFlush(offer);
	}
}
