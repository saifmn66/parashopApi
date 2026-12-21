package com.example.inventory_service.messaging;

import com.example.inventory_service.dto.LowStockEvent;
import com.example.inventory_service.entity.Inventory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Publishes low-stock alerts to RabbitMQ when inventory drops to or below its threshold.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LowStockEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange:parashop.notification.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-key:notification.low-stock}")
    private String routingKey;

    public void publishIfLowStock(Inventory inventory) {
        if (!inventory.isLowStock()) {
            return;
        }
        LowStockEvent event = LowStockEvent.builder()
                .productId(inventory.getProductId())
                .sku(inventory.getSku())
                .currentQuantity(inventory.getQuantity())
                .lowStockThreshold(inventory.getLowStockThreshold())
                .message(String.format(
                        "Low stock alert for SKU %s (productId=%d): current quantity %d is at or below threshold %d",
                        inventory.getSku(),
                        inventory.getProductId(),
                        inventory.getQuantity(),
                        inventory.getLowStockThreshold()))
                .timestamp(LocalDateTime.now())
                .build();

        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
            log.info("Published low-stock event for SKU {} (qty={})", inventory.getSku(), inventory.getQuantity());
        } catch (AmqpException ex) {
            // Log without failing the stock transaction if the broker is temporarily unavailable
            log.warn("Failed to publish low-stock event for SKU {}: {}", inventory.getSku(), ex.getMessage());
        }
    }
}
