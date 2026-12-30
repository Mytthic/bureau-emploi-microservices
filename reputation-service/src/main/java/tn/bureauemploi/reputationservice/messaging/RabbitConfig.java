package tn.bureauemploi.reputationservice.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * RabbitMQ setup of reputation-service (created automatically in RabbitMQ at startup).
 *
 *   exchange "bureau.exchange" (topic, shared by the whole team)
 *      |-- routing key "application.accepted" --> queue "reputation.application-accepted.queue"  (we LISTEN)
 *      |                                               | message that fails
 *      |                                               v
 *      |                                          queue "reputation.application-accepted.dlq" (dead letters)
 *      |-- routing key "complaint.opened"      --> whoever is interested (we PUBLISH)
 *      |-- routing key "complaint-request.submitted" --> user-service, for the notifications (we PUBLISH)
 *
 * The full contract (JSON of each event) is in reputation-service/EVENTS.md.
 */
@Configuration
public class RabbitConfig {

	public static final String EXCHANGE = "bureau.exchange";

	public static final String APPLICATION_ACCEPTED_KEY = "application.accepted";
	public static final String APPLICATION_ACCEPTED_QUEUE = "reputation.application-accepted.queue";
	public static final String APPLICATION_ACCEPTED_DLQ = "reputation.application-accepted.dlq";

	public static final String COMPLAINT_OPENED_KEY = "complaint.opened";
	public static final String COMPLAINT_REQUEST_SUBMITTED_KEY = "complaint-request.submitted";

	/** Topic exchange: messages are routed by their routing key ("application.accepted"...). */
	@Bean
	public TopicExchange bureauExchange() {
		return new TopicExchange(EXCHANGE, true, false);   // durable, not auto-deleted
	}

	/** Our queue for ApplicationAccepted. A message that fails goes to the dead-letter queue. */
	@Bean
	public Queue applicationAcceptedQueue() {
		return QueueBuilder.durable(APPLICATION_ACCEPTED_QUEUE)
				.deadLetterExchange("")                         // default exchange...
				.deadLetterRoutingKey(APPLICATION_ACCEPTED_DLQ) // ...sends it to the DLQ
				.build();
	}

	/** Dead-letter queue: failed messages wait here so we can inspect them (RabbitMQ UI). */
	@Bean
	public Queue applicationAcceptedDlq() {
		return QueueBuilder.durable(APPLICATION_ACCEPTED_DLQ).build();
	}

	@Bean
	public Binding applicationAcceptedBinding(Queue applicationAcceptedQueue, TopicExchange bureauExchange) {
		return BindingBuilder.bind(applicationAcceptedQueue).to(bureauExchange).with(APPLICATION_ACCEPTED_KEY);
	}

	/** Messages are sent and read as JSON (with Spring's ObjectMapper: dates as "2026-12-07T18:00:00"). */
	@Bean
	public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
		return new Jackson2JsonMessageConverter(objectMapper);
	}
}
