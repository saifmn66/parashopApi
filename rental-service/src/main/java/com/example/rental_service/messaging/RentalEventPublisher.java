package com.example.rental_service.messaging;

import com.example.rental_service.dto.RentalEvent;
import com.example.rental_service.entity.Rental;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class RentalEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange:parashop.notification.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-key-prefix:rental}")
    private String routingKeyPrefix;

    public void publish(String eventType, Rental rental, String message) {
        String routingKey = routingKeyPrefix + "." + eventType.toLowerCase();
        RentalEvent event = RentalEvent.builder()
                .eventType(eventType)
                .rentalId(rental.getId())
                .customerId(rental.getCustomerId())
                .materialId(rental.getMaterial().getId())
                .materialName(rental.getMaterial().getName())
                .quantity(rental.getQuantity())
                .startDate(rental.getStartDate())
                .endDate(rental.getEndDate())
                .totalPrice(rental.getTotalPrice())
                .depositAmount(rental.getDepositAmount())
                .status(rental.getStatus())
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();

        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
            log.info("Published rental event {} (routingKey={}) for rentalId={}", eventType, routingKey, rental.getId());
        } catch (AmqpException ex) {
            // Do not roll back the rental transaction if the broker is temporarily unavailable
            log.warn("Failed to publish rental event {} for rentalId={}: {}", eventType, rental.getId(), ex.getMessage());
        }
    }
}
