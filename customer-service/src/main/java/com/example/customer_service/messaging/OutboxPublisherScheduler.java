package com.example.customer_service.messaging;

import com.example.customer_service.entity.OutboxEvent;
import com.example.customer_service.entity.OutboxStatus;
import com.example.customer_service.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Periodically relays PENDING outbox events to RabbitMQ.
 */
@Component
@ConditionalOnProperty(name = "app.outbox.scheduler.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisherScheduler {

    private final OutboxEventRepository outboxEventRepository;
    private final OrderEventPublisher orderEventPublisher;

    @Value("${app.outbox.max-retries:5}")
    private int maxRetries;

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:3000}")
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> pending = outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        for (OutboxEvent event : pending) {
            try {
                orderEventPublisher.publishRawJson(
                        event.getExchangeName(),
                        event.getRoutingKey(),
                        event.getEventId(),
                        event.getEventType(),
                        event.getPayload()
                );
                event.setStatus(OutboxStatus.SENT);
                event.setPublishedAt(LocalDateTime.now());
                event.setLastError(null);
            } catch (Exception ex) {
                int nextRetry = event.getRetryCount() + 1;
                event.setRetryCount(nextRetry);
                String msg = ex.getMessage();
                event.setLastError(msg != null && msg.length() > 1000 ? msg.substring(0, 1000) : msg);
                if (nextRetry >= maxRetries) {
                    event.setStatus(OutboxStatus.FAILED);
                    log.error("Outbox event {} permanently failed after {} attempts", event.getEventId(), nextRetry, ex);
                } else {
                    log.warn("Outbox publish attempt {}/{} failed for eventId={}: {}",
                            nextRetry, maxRetries, event.getEventId(), msg);
                }
            }
            outboxEventRepository.save(event);
        }
    }
}
