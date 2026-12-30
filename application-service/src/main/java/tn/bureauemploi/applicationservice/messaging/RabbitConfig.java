package tn.bureauemploi.applicationservice.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the RabbitMQ objects MS3 needs. Spring creates them in RabbitMQ automatically
 * the first time it connects (if they already exist, nothing changes).
 */
@Configuration
@EnableConfigurationProperties(MessagingProperties.class)
public class RabbitConfig {

	/** Topic exchange: messages are routed by routing key, e.g. application.accepted */
	@Bean
	public TopicExchange bureauExchange(MessagingProperties props) {
		return new TopicExchange(props.exchange(), true, false);
	}

	/** The messages we receive (UserListener) are JSON. */
	@Bean
	public MessageConverter jsonMessageConverter() {
		return new Jackson2JsonMessageConverter();
	}

	/** Development queue receiving every application.* event (max 1000 messages kept). */
	@Bean
	public Queue applicationEventsMonitorQueue(MessagingProperties props) {
		return QueueBuilder.durable(props.monitorQueue()).maxLength(1000L).build();
	}

	@Bean
	public Binding applicationEventsMonitorBinding(Queue applicationEventsMonitorQueue, TopicExchange bureauExchange) {
		return BindingBuilder.bind(applicationEventsMonitorQueue).to(bureauExchange).with("application.#");
	}
}
