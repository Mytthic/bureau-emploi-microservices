package tn.bureauemploi.applicationservice.messaging;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RabbitMQ names used by MS3 (prefix "ms3.messaging").
 *
 * exchange     : topic exchange shared by the team (default bureau.exchange)
 * monitorQueue : a queue bound to "application.#" so you can SEE the events in the RabbitMQ UI
 *                (MS5 will create its own queue; this one is only for development / demo)
 */
@ConfigurationProperties(prefix = "ms3.messaging")
public record MessagingProperties(String exchange, String monitorQueue) {

	public MessagingProperties {
		exchange = (exchange == null || exchange.isBlank()) ? "bureau.exchange" : exchange;
		monitorQueue = (monitorQueue == null || monitorQueue.isBlank()) ? "ms3.application-events.monitor" : monitorQueue;
	}
}
