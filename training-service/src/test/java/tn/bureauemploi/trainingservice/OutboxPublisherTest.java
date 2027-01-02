package tn.bureauemploi.trainingservice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import tn.bureauemploi.trainingservice.entity.OutboxEvent;
import tn.bureauemploi.trainingservice.messaging.OutboxPublisher;
import tn.bureauemploi.trainingservice.repository.OutboxEventRepository;

/** RabbitMQ down: the event waits. RabbitMQ back: the event is sent. Nothing is lost. */
class OutboxPublisherTest extends ApiTest {

	@MockitoBean
	RabbitTemplate rabbitTemplate;
	@Autowired
	OutboxPublisher publisher;
	@Autowired
	OutboxEventRepository outbox;

	@Test
	void anEventIsNeverLost() throws Exception {
		expect(post("/api/sessions/" + openSession(5) + "/enrollments", ahmed), 201);

		doThrow(new AmqpException("RabbitMQ is down")).when(rabbitTemplate)
				.send(any(String.class), any(String.class), any(Message.class));
		publisher.publishPending();
		assertThat(outbox.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc()).isNotEmpty()
				.first().extracting("attempts").isEqualTo(1);

		doNothing().when(rabbitTemplate).send(any(String.class), any(String.class), any(Message.class));
		publisher.publishPending();
		assertThat(outbox.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc()).isEmpty();
		verify(rabbitTemplate, atLeastOnce())
				.send(eq("bureau.exchange"), eq("training.enrollment-created"), any(Message.class));
	}

	/** user-service listens to it, to notify the admin. */
	@Test
	void aSubmittedTrainingIsAnnounced() throws Exception {
		expect(post("/api/trainers/me", mohamed, TRAINER), 201);
		String training = submitted(TRAINING);
		assertThat(outbox.findAll()).filteredOn(e -> e.getRoutingKey().equals("training.submitted"))
				.anyMatch(e -> e.getPayload().contains(training));
	}

	private List<String> eventsAbout(String id) {
		return outbox.findAll().stream().filter(e -> e.getPayload().contains(id))
				.sorted(Comparator.comparing(OutboxEvent::getCreatedAt)).map(OutboxEvent::getRoutingKey).toList();
	}

	/** The candidate and the trainer are told what the other one does. */
	@Test
	void theLifeOfASessionIsAnnounced() throws Exception {
		LocalDate day = LocalDate.now().plusDays(2);
		String url = "/api/sessions/" + created(post("/api/trainings/" + publishedTraining() + "/sessions", mohamed,
				session(5, day, day)));
		String session = url.substring(url.lastIndexOf('/') + 1);
		User ali = User.of("Ali", "CANDIDAT");
		String enrollment = created(post(url + "/enrollments", ahmed));
		String other = created(post(url + "/enrollments", ali));
		expect(post("/api/enrollments/" + other + "/cancel", ali), 200);
		expect(call(HttpMethod.PUT, url, mohamed, session(9, day, day)), 200);               // more seats: nothing to say
		expect(call(HttpMethod.PUT, url, mohamed, session(9, day, day.plusDays(1))), 200);   // new date
		expect(post(url + "/cancel", mohamed), 200);

		assertThat(eventsAbout(enrollment)).containsExactly("training.enrollment-created", "training.session-changed",
				"training.session-cancelled");
		assertThat(eventsAbout(other)).containsExactly("training.enrollment-created", "training.enrollment-cancelled");
		assertThat(outbox.findAll()).filteredOn(e -> e.getPayload().contains(session))
				.allMatch(e -> e.getPayload().contains("\"trainerId\":\"" + mohamed.id()));
	}

	@Test
	void theTrainerKnowsTheDecisionOfTheAdmin() throws Exception {
		expect(post("/api/trainers/me", mohamed, TRAINER), 201);
		String training = submitted(TRAINING);
		expect(post("/api/trainings/" + training + "/reject", admin, "{\"reason\":\"Too short\"}"), 200);
		expect(post("/api/trainings/" + training + "/submit", mohamed), 200);
		expect(post("/api/trainings/" + training + "/approve", admin), 200);
		expect(post("/api/trainings/" + training + "/archive", admin), 200);
		assertThat(eventsAbout(training)).containsExactly("training.submitted", "training.rejected",
				"training.submitted", "training.approved", "training.archived");

		String mine = submitted(TRAINING);
		expect(post("/api/trainings/" + mine + "/archive", mohamed), 200);
		assertThat(eventsAbout(mine)).containsExactly("training.submitted");   // he knows what he did
	}

	@Test
	void theTrainerKnowsThatTheProfileIsClosed() throws Exception {
		String trainer = created(post("/api/trainers/me", mohamed, TRAINER));
		for (boolean active : new boolean[] { false, false, true }) {   // twice the same: one event
			expect(patch("/api/trainers/" + trainer + "/active", admin, "{\"active\":" + active + "}"), 200);
		}
		assertThat(eventsAbout(mohamed.id().toString())).containsExactly("trainer.deactivated", "trainer.activated");
	}
}
