package tn.bureauemploi.reputationservice.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import tn.bureauemploi.reputationservice.client.CompanyDirectory;
import tn.bureauemploi.reputationservice.dto.AgentRequest;
import tn.bureauemploi.reputationservice.dto.ApproveRequest;
import tn.bureauemploi.reputationservice.dto.ComplaintRequestCreate;
import tn.bureauemploi.reputationservice.dto.ComplaintResponse;
import tn.bureauemploi.reputationservice.entity.EmploymentFollowUp;
import tn.bureauemploi.reputationservice.enums.ComplaintType;
import tn.bureauemploi.reputationservice.enums.FollowUpStatus;
import tn.bureauemploi.reputationservice.messaging.event.ApplicationAcceptedEvent;
import tn.bureauemploi.reputationservice.messaging.event.ComplaintOpenedEvent;
import tn.bureauemploi.reputationservice.messaging.event.ComplaintRequestSubmittedEvent;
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

	@MockitoBean CompanyDirectory companies;   // no real call to MS2: every company exists
	@Autowired MessageConverter converter;
	@Autowired ApplicationAcceptedListener listener;
	@Autowired EmploymentFollowUpRepository followUps;
	@Autowired AgentService agentService;
	@Autowired ComplaintRequestService complaintRequests;

	@Test
	void applicationAcceptedOpensOneFollowUp() {
		UUID app = UUID.randomUUID();
		ApplicationAcceptedEvent event = new ApplicationAcceptedEvent(app, UUID.randomUUID(), null,
				UUID.randomUUID(), UUID.randomUUID(), LocalDateTime.now());
		listener.onApplicationAccepted(event);
		listener.onApplicationAccepted(event);   // same event twice
		assertThat(followUps.findAll().stream().filter(f -> f.getApplicationId().equals(app))).hasSize(1);
	}

	@Test
	void invalidEventGoesToDeadLetterQueue() {
		assertThatThrownBy(() -> listener.onApplicationAccepted(
				new ApplicationAcceptedEvent(UUID.randomUUID(), UUID.randomUUID(), null, null, null, null)))
			.isInstanceOf(AmqpRejectAndDontRequeueException.class);
	}

	/**
	 * Contract with MS3: the exact JSON written by application-service (see its EVENTS.md).
	 * It has no recruiterId: the company is the recruiter who accepted (changedBy).
	 */
	@Test
	void realMessageFromApplicationServiceOpensAFollowUp() {
		UUID app = UUID.randomUUID();
		UUID ahmed = UUID.randomUUID();
		UUID sarah = UUID.randomUUID();
		String json = """
				{"eventId":"%s","eventType":"ApplicationAccepted","occurredAt":"2026-12-04T12:30:00.123456",
				 "applicationId":"%s","candidateId":"%s","jobOfferId":"%s",
				 "oldStatus":"INTERVIEWING","newStatus":"ACCEPTED","changedBy":"%s","comment":"Evaluation positive"}
				""".formatted(UUID.randomUUID(), app, ahmed, UUID.randomUUID(), sarah);

		listener.onApplicationAccepted(read(json));

		EmploymentFollowUp followUp = followUps.findAll().stream()
				.filter(f -> f.getApplicationId().equals(app)).findFirst().orElseThrow();
		assertThat(followUp.getCandidateId()).isEqualTo(ahmed);
		assertThat(followUp.getRecruiterId()).isEqualTo(sarah);
		assertThat(followUp.getStatus()).isEqualTo(FollowUpStatus.PENDING_CONFIRMATION);
	}

	/** If MS3 adds recruiterId one day, it wins over changedBy. */
	@Test
	void recruiterIdIsUsedFirstWhenPresent() {
		UUID company = UUID.randomUUID();
		assertThat(new ApplicationAcceptedEvent(null, null, company, UUID.randomUUID(), null, null)
				.hiringRecruiterId()).isEqualTo(company);
	}

	/** Reads the JSON the same way as RabbitMQ does in production (same converter, same headers as MS3). */
	private ApplicationAcceptedEvent read(String json) {
		MessageProperties headers = new MessageProperties();
		headers.setContentType(MessageProperties.CONTENT_TYPE_JSON);
		headers.setContentEncoding(StandardCharsets.UTF_8.name());
		headers.setType("ApplicationAccepted");
		headers.setInferredArgumentType(ApplicationAcceptedEvent.class);
		return (ApplicationAcceptedEvent) converter.fromMessage(
				new Message(json.getBytes(StandardCharsets.UTF_8), headers));
	}

	@Test
	void aRequestForHelpIsAnnounced() {
		UUID req = complaintRequests.create(UUID.randomUUID(),
				new ComplaintRequestCreate(UUID.randomUUID(), "Hours", "12h a day", null)).id();

		verify(rabbitTemplate).convertAndSend(eq(RabbitConfig.EXCHANGE),
				eq(RabbitConfig.COMPLAINT_REQUEST_SUBMITTED_KEY),
				argThat((Object o) -> o instanceof ComplaintRequestSubmittedEvent e && e.requestId().equals(req)));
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
