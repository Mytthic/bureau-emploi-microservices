package tn.bureauemploi.candidateservice.messaging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.bureauemploi.candidateservice.entity.OutboxEvent;
import tn.bureauemploi.candidateservice.repository.OutboxEventRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxRelayTest {

    @Mock OutboxEventRepository repository;
    @Mock RabbitTemplate rabbitTemplate;
    @InjectMocks OutboxRelay relay;

    private OutboxEvent pendingEvent() {
        OutboxEvent event = new OutboxEvent();
        event.setId(UUID.randomUUID());
        event.setAggregateType("Candidate");
        event.setAggregateId(UUID.randomUUID());
        event.setEventType("CandidateProfileCreated");
        event.setRoutingKey("candidate.profile.created");
        event.setPayload("{\"eventType\":\"CandidateProfileCreated\"}");
        event.setCreatedAt(LocalDateTime.now());
        return event;
    }

    @Test
    void publishPendingMarksEventPublishedOnSuccess() {
        OutboxEvent event = pendingEvent();
        when(repository.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(event));

        relay.publishPending();

        verify(rabbitTemplate).send(eq(RabbitMqConfig.EXCHANGE_NAME), eq("candidate.profile.created"), any(Message.class));
        assertNotNull(event.getPublishedAt());
        assertNull(event.getLastError());
    }

    @Test
    void publishPendingRecordsErrorAndLeavesEventUnpublishedOnBrokerFailure() {
        OutboxEvent event = pendingEvent();
        when(repository.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(event));
        doThrow(new AmqpConnectException(new RuntimeException("RabbitMQ down")))
                .when(rabbitTemplate).send(any(), any(), any(Message.class));

        relay.publishPending();

        assertNull(event.getPublishedAt());
        assertEquals(1, event.getRetryCount());
        assertNotNull(event.getLastError());
    }
}
