package tn.bureauemploi.jobservice.messaging;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

@Component
public class JobOfferEventPublisher {
	private static final Logger log = LoggerFactory.getLogger(JobOfferEventPublisher.class);

	private final RabbitTemplate rabbitTemplate;

	public JobOfferEventPublisher(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	/** Only for a notification: if RabbitMQ is stopped, the offer is still submitted. */
	public void publishSubmitted(UUID jobOfferId, String jobTitle, String companyName) {
		try {
			rabbitTemplate.convertAndSend("bureau.exchange", "job.offer.submitted", new JobOfferSubmittedEvent(
					UUID.randomUUID(), "JobOfferSubmitted", "1.0", jobOfferId, jobTitle, companyName, Instant.now()));
		} catch (AmqpException e) {
			log.warn("JobOfferSubmitted not sent for offer {}: {}", jobOfferId, e.getMessage());
		}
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
