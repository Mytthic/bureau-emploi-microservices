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

import tn.bureauemploi.jobservice.entity.JobOffer;
import tn.bureauemploi.jobservice.entity.Recruiter;

@Component
public class JobOfferEventPublisher {
	private static final Logger log = LoggerFactory.getLogger(JobOfferEventPublisher.class);

	private final RabbitTemplate rabbitTemplate;

	public JobOfferEventPublisher(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	public void publishSubmitted(UUID jobOfferId, String jobTitle, String companyName) {
		send("job.offer.submitted", new JobOfferSubmittedEvent(UUID.randomUUID(), "JobOfferSubmitted", "1.0",
				jobOfferId, jobTitle, companyName, Instant.now()));
	}

	public void publishOfferApproved(JobOffer offer) {
		send("job.offer.approved", about("JobOfferApproved", offer.getRecruiter(), offer));
	}

	public void publishOfferRejected(JobOffer offer) {
		send("job.offer.rejected", about("JobOfferRejected", offer.getRecruiter(), offer));
	}

	public void publishOfferExpired(JobOffer offer) {
		send("job.offer.expired", about("JobOfferExpired", offer.getRecruiter(), offer));
	}

	/** A new company, or a new name or number: the admin must verify it. */
	public void publishCompanySubmitted(Recruiter recruiter) {
		send("recruiter.submitted", about("RecruiterSubmitted", recruiter, null));
	}

	public void publishCompanyVerified(Recruiter recruiter) {
		send("recruiter.verified", about("RecruiterVerified", recruiter, null));
	}

	public void publishCompanyRejected(Recruiter recruiter) {
		send("recruiter.rejected", about("RecruiterRejected", recruiter, null));
	}

	private static RecruiterEvent about(String eventType, Recruiter recruiter, JobOffer offer) {
		return new RecruiterEvent(UUID.randomUUID(), eventType, "1.0", recruiter.getKeycloakUserId(),
				recruiter.getCompanyName(), offer == null ? null : offer.getId(),
				offer == null ? null : offer.getTitle(), Instant.now());
	}

	/** Only for a notification: if RabbitMQ is stopped, the action of the user still works. */
	private void send(String routingKey, Object event) {
		try {
			rabbitTemplate.convertAndSend("bureau.exchange", routingKey, event);
		} catch (AmqpException e) {
			log.warn("{} not sent: {}", routingKey, e.getMessage());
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
