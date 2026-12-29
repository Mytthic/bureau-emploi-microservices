package tn.bureauemploi.applicationservice.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Turns on @Scheduled tasks (the OutboxPublisher every 5 s).
 * Disabled in the tests (ms3.outbox.scheduling-enabled=false) because there is no RabbitMQ there.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "ms3.outbox.scheduling-enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
