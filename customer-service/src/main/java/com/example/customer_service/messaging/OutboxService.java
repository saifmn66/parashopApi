package com.example.customer_service.messaging;

import com.example.customer_service.dto.OrderEvent;
import com.example.customer_service.entity.OutboxEvent;
import com.example.customer_service.entity.OutboxStatus;
import com.example.customer_service.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * Writes domain events to the {@code outbox_events} table inside the caller's database transaction
 * so event persistence is atomic with order writes.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.rabbitmq.exchange:parashop.exchange}")
    private String exchangeName;

    public OutboxEvent enqueueOrderEvent(String routingKey, OrderEvent event) {
        String payload = objectMapper.writeValueAsString(event);
        OutboxEvent outbox = OutboxEvent.builder()
                .eventId(event.getEventId())
                .aggregateType("ORDER")
                .aggregateId(String.valueOf(event.getOrderId()))
                .eventType(event.getEventType())
                .exchangeName(exchangeName)
                .routingKey(routingKey)
                .payload(payload)
                .status(OutboxStatus.PENDING)
                .retryCount(0)
                .build();
        OutboxEvent saved = outboxEventRepository.save(outbox);
        log.debug("Enqueued outbox event id={}, eventId={}, routingKey={}",
                saved.getId(), saved.getEventId(), routingKey);
        return saved;
    }
}
