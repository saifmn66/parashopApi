package com.example.notification_service.messaging;

import com.example.notification_service.dto.LowStockEvent;
import com.example.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Listens for inventory low-stock events from RabbitMQ and records persistent admin notifications.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LowStockEventListener {

    private final NotificationService notificationService;

    @RabbitListener(queues = {
            "${app.rabbitmq.inventory-queue:inventory.notification.queue}",
            "${app.rabbitmq.queue:parashop.notification.queue}"
    })
    public void handleLowStockEvent(LowStockEvent event) {
        log.info("Received low-stock event for productId={}, sku={}", event.getProductId(), event.getSku());
        notificationService.createLowStockNotification(event);
    }
}
