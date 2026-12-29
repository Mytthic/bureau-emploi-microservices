package tn.bureauemploi.candidateservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.bureauemploi.candidateservice.entity.OutboxEvent;
import tn.bureauemploi.candidateservice.repository.OutboxEventRepository;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/** Relais asynchrone : publie vers RabbitMQ les événements non encore envoyés. */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.outbox.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelay {

    private final OutboxEventRepository repository;
    private final RabbitTemplate rabbitTemplate;

    @Scheduled(fixedDelayString = "${app.outbox.poll-delay-ms:5000}")
    @Transactional
    public void publishPending() {
        List<OutboxEvent> pending = repository.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc();
        for (OutboxEvent event : pending) {
            try {
                MessageProperties props = new MessageProperties();
                props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
                props.setContentEncoding(StandardCharsets.UTF_8.name());
                props.setMessageId(event.getId() != null ? event.getId().toString() : null);
                props.setType(event.getEventType());
                Message message = new Message(event.getPayload().getBytes(StandardCharsets.UTF_8), props);
                rabbitTemplate.send(RabbitMqConfig.EXCHANGE_NAME, event.getRoutingKey(), message);
                event.setPublishedAt(LocalDateTime.now());
                event.setLastError(null);
            } catch (RuntimeException ex) {
                event.setRetryCount(event.getRetryCount() + 1);
                String msg = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                event.setLastError(msg.length() > 1000 ? msg.substring(0, 1000) : msg);
                log.warn("Échec de publication outbox {} (tentative {}): {}", event.getId(), event.getRetryCount(), msg);
            }
        }
    }
}
