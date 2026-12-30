package tn.bureauemploi.trainingservice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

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
}
