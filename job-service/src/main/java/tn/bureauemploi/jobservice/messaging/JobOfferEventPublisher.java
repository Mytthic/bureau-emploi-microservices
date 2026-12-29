package tn.bureauemploi.jobservice.messaging;

import java.time.Instant;
import java.util.UUID;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

@Component
public class JobOfferEventPublisher {
	private final RabbitTemplate rabbitTemplate;

	public JobOfferEventPublisher(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	public void publishPublished(UUID jobOfferId, UUID recruiterId) {
		publish("JobOfferPublished", "job.offer.published", jobOfferId, recruiterId);
	}

	public void publishClosed(UUID jobOfferId, UUID recruiterId) {
		publish("JobOfferClosed", "job.offer.closed", jobOfferId, recruiterId);
	}

	private void publish(String eventType, String routingKey, UUID jobOfferId, UUID recruiterId) {
		rabbitTemplate.convertAndSend("bureau.exchange", routingKey,
				new JobOfferEvent(eventType, "1.0", jobOfferId, recruiterId, Instant.now()));
	}

	@Configuration
	static class RabbitMqConfig {
		@Bean
		TopicExchange bureauExchange() {
			return new TopicExchange("bureau.exchange", true, false);
		}

		@Bean
		MessageConverter messageConverter() {
			return new Jackson2JsonMessageConverter();
		}
	}
}
