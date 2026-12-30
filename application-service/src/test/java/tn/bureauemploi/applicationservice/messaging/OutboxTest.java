package tn.bureauemploi.applicationservice.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.jayway.jsonpath.JsonPath;

import tn.bureauemploi.applicationservice.client.JobServiceApi.JobOfferSummary;
import tn.bureauemploi.applicationservice.client.StaticJobOfferClient;
import tn.bureauemploi.applicationservice.entity.OutboxEvent;
import tn.bureauemploi.applicationservice.repository.OutboxEventRepository;

/**
 * Step 5 tests: every status change writes an event in the outbox,
 * and OutboxPublisher sends it to RabbitMQ (RabbitTemplate is a mock: no RabbitMQ needed).
 */
@SpringBootTest
@AutoConfigureMockMvc
class OutboxTest {

	private static final UUID AHMED = UUID.randomUUID();
	private static final UUID SARAH = UUID.randomUUID();

	@Autowired
	private MockMvc mvc;
	@Autowired
	private OutboxEventRepository outboxRepository;
	@Autowired
	private OutboxPublisher publisher;

	/** Replaces the real RabbitTemplate: we only check what would be sent. */
	@MockitoBean
	private RabbitTemplate rabbitTemplate;
	@MockitoSpyBean
	private StaticJobOfferClient jobOffers;

	@BeforeEach
	void clean() {
		outboxRepository.deleteAll();
		reset(rabbitTemplate);
	}

	private static RequestPostProcessor user(UUID id, String role) {
		return jwt().jwt(j -> j.subject(id.toString()).claim("preferred_username", "user"))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private UUID applyAndMove(String... statuses) throws Exception {
		String json = mvc.perform(post("/api/applications").with(user(AHMED, "CANDIDAT"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"jobOfferId\":\"" + UUID.randomUUID() + "\",\"cvId\":\"" + UUID.randomUUID() + "\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String id = JsonPath.read(json, "$.id");
		for (String s : statuses) {
			mvc.perform(patch("/api/applications/" + id + "/status").with(user(SARAH, "RECRUTEUR"))
							.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + s + "\",\"comment\":\"A reason\"}"))
					.andExpect(status().isOk());
		}
		return UUID.fromString(id);
	}

	@Test
	void eachStatusChangeWritesOneEvent_withTheRightNameAndRoutingKey() throws Exception {
		UUID appId = applyAndMove("UNDER_REVIEW", "SHORTLISTED", "INTERVIEWING", "ACCEPTED");

		List<OutboxEvent> events = outboxRepository.findByAggregateIdOrderByCreatedAtAsc(appId);
		assertThat(events).extracting(OutboxEvent::getEventType).containsExactly(
				"ApplicationSubmitted", "ApplicationUnderReview", "ApplicationShortlisted",
				"ApplicationInterviewing", "ApplicationAccepted");
		assertThat(events.get(4).getRoutingKey()).isEqualTo("application.accepted");
		assertThat(events).allMatch(e -> e.getPublishedAt() == null);   // not sent yet

		// the JSON payload carries what MS5 needs
		String payload = events.get(4).getPayload();
		assertThat((String) JsonPath.read(payload, "$.applicationId")).isEqualTo(appId.toString());
		assertThat((String) JsonPath.read(payload, "$.candidateId")).isEqualTo(AHMED.toString());
		assertThat((String) JsonPath.read(payload, "$.oldStatus")).isEqualTo("INTERVIEWING");
		assertThat((String) JsonPath.read(payload, "$.newStatus")).isEqualTo("ACCEPTED");
	}

	/** For the notifications of user-service (MS0). */
	@Test
	void theEventSaysWhichOfferAndWhichRecruiter() throws Exception {
		doReturn(Optional.of(new JobOfferSummary(UUID.randomUUID(), "Java Developer", "TechCorp", SARAH, true)))
				.when(jobOffers).describe(any());
		UUID appId = applyAndMove();

		String payload = outboxRepository.findByAggregateIdOrderByCreatedAtAsc(appId).get(0).getPayload();
		assertThat((String) JsonPath.read(payload, "$.jobTitle")).isEqualTo("Java Developer");
		assertThat((String) JsonPath.read(payload, "$.companyName")).isEqualTo("TechCorp");
		assertThat((String) JsonPath.read(payload, "$.recruiterId")).isEqualTo(SARAH.toString());
	}

	@Test
	void refusedChangeWritesNoEvent() throws Exception {
		UUID appId = applyAndMove();
		mvc.perform(patch("/api/applications/" + appId + "/status").with(user(SARAH, "RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACCEPTED\"}"))
				.andExpect(status().isConflict());
		// only ApplicationSubmitted: the refused change was rolled back with its event
		assertThat(outboxRepository.findByAggregateIdOrderByCreatedAtAsc(appId)).hasSize(1);
	}

	@Test
	void publisherSendsPendingEvents_andMarksThemPublished() throws Exception {
		applyAndMove("REJECTED");   // 2 events: submitted + rejected

		int sent = publisher.publishPending();

		assertThat(sent).isEqualTo(2);
		verify(rabbitTemplate).send(eq("bureau.exchange"), eq("application.submitted"), any(Message.class));
		verify(rabbitTemplate).send(eq("bureau.exchange"), eq("application.rejected"), any(Message.class));
		assertThat(outboxRepository.countByPublishedAtIsNull()).isZero();

		// next run: nothing left to send
		reset(rabbitTemplate);
		assertThat(publisher.publishPending()).isZero();
		verify(rabbitTemplate, never()).send(anyString(), anyString(), any(Message.class));
	}

	/** Regression test: the scheduled task must also save "published", otherwise events are sent again and again. */
	@Test
	void scheduledRun_marksEventsPublished_soTheyAreNotSentTwice() throws Exception {
		applyAndMove("UNDER_REVIEW");   // 2 events

		publisher.scheduledRun();
		publisher.scheduledRun();   // second run: nothing new to send

		verify(rabbitTemplate, times(2)).send(anyString(), anyString(), any(Message.class));
		assertThat(outboxRepository.countByPublishedAtIsNull()).isZero();
	}

	@Test
	void whenRabbitMqIsDown_eventsStayPending_andAreSentLater() throws Exception {
		applyAndMove();   // 1 event
		doThrow(new AmqpConnectException(new java.net.ConnectException("down")))
				.when(rabbitTemplate).send(anyString(), anyString(), any(Message.class));

		assertThat(publisher.publishPending()).isZero();
		assertThat(outboxRepository.countByPublishedAtIsNull()).isEqualTo(1);
		assertThat(outboxRepository.findAll().get(0).getAttempts()).isEqualTo(1);

		reset(rabbitTemplate);   // RabbitMQ is back
		assertThat(publisher.publishPending()).isEqualTo(1);
		verify(rabbitTemplate, times(1)).send(anyString(), anyString(), any(Message.class));
		assertThat(outboxRepository.countByPublishedAtIsNull()).isZero();
	}
}
