package tn.bureauemploi.reputationservice.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import tn.bureauemploi.reputationservice.dto.AgentRequest;
import tn.bureauemploi.reputationservice.dto.ApproveRequest;
import tn.bureauemploi.reputationservice.dto.ComplaintRequestCreate;
import tn.bureauemploi.reputationservice.dto.ComplaintResponse;
import tn.bureauemploi.reputationservice.enums.ComplaintType;
import tn.bureauemploi.reputationservice.messaging.event.ApplicationAcceptedEvent;
import tn.bureauemploi.reputationservice.messaging.event.ComplaintOpenedEvent;
import tn.bureauemploi.reputationservice.repository.EmploymentFollowUpRepository;
import tn.bureauemploi.reputationservice.service.AgentService;
import tn.bureauemploi.reputationservice.service.ComplaintRequestService;

/**
 * RabbitMQ logic without a real RabbitMQ:
 *  - the listener method is called directly with an event;
 *  - RabbitTemplate is replaced by a Mockito mock, we check what would be sent.
 * No @Transactional here: the transactions must really COMMIT for AFTER_COMMIT to run.
 */
@SpringBootTest
class MessagingTest {

	@MockitoBean RabbitTemplate rabbitTemplate;

	@Autowired ApplicationAcceptedListener listener;
	@Autowired EmploymentFollowUpRepository followUps;
	@Autowired AgentService agentService;
	@Autowired ComplaintRequestService complaintRequests;

	@Test
	void applicationAcceptedOpensOneFollowUp() {
		UUID app = UUID.randomUUID();
		ApplicationAcceptedEvent event = new ApplicationAcceptedEvent(app, UUID.randomUUID(), UUID.randomUUID(),
				UUID.randomUUID(), LocalDateTime.now());
		listener.onApplicationAccepted(event);
		listener.onApplicationAccepted(event);   // same event twice
		assertThat(followUps.findAll().stream().filter(f -> f.getApplicationId().equals(app))).hasSize(1);
	}

	@Test
	void invalidEventGoesToDeadLetterQueue() {
		assertThatThrownBy(() -> listener.onApplicationAccepted(
				new ApplicationAcceptedEvent(UUID.randomUUID(), null, null, null, null)))
			.isInstanceOf(AmqpRejectAndDontRequeueException.class);
	}

	@Test
	void approvingARequestPublishesComplaintOpened() {
		UUID nadia = UUID.randomUUID();
		UUID ahmed = UUID.randomUUID();
		agentService.createMyProfile(nadia, new AgentRequest("Nadia", "B", null));
		UUID req = complaintRequests.create(ahmed,
				new ComplaintRequestCreate(UUID.randomUUID(), "Hours", "12h a day", null)).id();
		complaintRequests.review(nadia, req);
		ComplaintResponse complaint = complaintRequests.approve(nadia, req, new ApproveRequest(ComplaintType.WORKING_HOURS));

		verify(rabbitTemplate).convertAndSend(eq(RabbitConfig.EXCHANGE), eq(RabbitConfig.COMPLAINT_OPENED_KEY),
				argThat((Object o) -> o instanceof ComplaintOpenedEvent e
						&& e.complaintId().equals(complaint.id())
						&& e.eventType().equals("ComplaintOpened")
						&& e.requesterKeycloakId().equals(ahmed)));
	}
}
