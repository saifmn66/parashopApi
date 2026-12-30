package com.example.notification_service.messaging;

import com.example.notification_service.dto.OrderEvent;
import com.example.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes order lifecycle events ({@code ORDER_CREATED}, {@code ORDER_STATUS_CHANGED},
 * {@code PAYMENT_FAILED}) from {@code order.notification.queue}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventListener {

    private final NotificationService notificationService;

    @RabbitListener(queues = "${app.rabbitmq.order-queue:order.notification.queue}")
    public void handleOrderEvent(OrderEvent event) {
        log.info("Received order event: eventId={}, type={}, orderNumber={}, status={}",
                event.getEventId(), event.getEventType(), event.getOrderNumber(), event.getStatus());
        notificationService.processOrderEvent(event);
    }
}
