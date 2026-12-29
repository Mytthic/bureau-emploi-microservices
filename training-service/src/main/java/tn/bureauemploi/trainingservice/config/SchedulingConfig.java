package tn.bureauemploi.trainingservice.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Scheduled (OutboxPublisher). Off in the tests, where there is no RabbitMQ. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "training.outbox.scheduling-enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
