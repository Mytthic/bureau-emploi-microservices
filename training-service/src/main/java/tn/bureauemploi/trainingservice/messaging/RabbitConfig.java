package tn.bureauemploi.trainingservice.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** RabbitMQ objects of MS4. Spring creates them at the first connection. */
@Configuration
public class RabbitConfig {

	/** Topic exchange shared by the whole team. */
	public static final String EXCHANGE = "bureau.exchange";

	/** Development queue: shows our events in the RabbitMQ UI (http://localhost:15672). */
	public static final String MONITOR_QUEUE = "ms4.training-events.monitor";

	@Bean
	public TopicExchange bureauExchange() {
		return new TopicExchange(EXCHANGE, true, false);
	}

	@Bean
	public Queue trainingEventsMonitorQueue() {
		return QueueBuilder.durable(MONITOR_QUEUE).maxLength(1000L).build();
	}

	@Bean
	public Binding trainingEventsBinding(Queue trainingEventsMonitorQueue, TopicExchange bureauExchange) {
		return BindingBuilder.bind(trainingEventsMonitorQueue).to(bureauExchange).with("training.#");
	}

	@Bean
	public Binding certificateEventsBinding(Queue trainingEventsMonitorQueue, TopicExchange bureauExchange) {
		return BindingBuilder.bind(trainingEventsMonitorQueue).to(bureauExchange).with("certificate.#");
	}
}
