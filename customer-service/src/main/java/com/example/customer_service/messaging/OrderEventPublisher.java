package com.example.customer_service.messaging;

import com.example.customer_service.dto.OrderEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Publishes serialized JSON order events directly to RabbitMQ with persistent delivery.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishRawJson(String exchange, String routingKey, String eventId, String eventType, String jsonPayload) {
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setContentEncoding(StandardCharsets.UTF_8.name());
        props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        props.setMessageId(eventId);
        props.setType(eventType);

        Message message = new Message(jsonPayload.getBytes(StandardCharsets.UTF_8), props);
        rabbitTemplate.send(exchange, routingKey, message);
        log.info("Published outbox event eventId={}, type={}, routingKey={}", eventId, eventType, routingKey);
    }

    public void publish(String exchange, String routingKey, OrderEvent event) {
        rabbitTemplate.convertAndSend(exchange, routingKey, event);
        log.info("Published order event eventId={}, type={}, orderNumber={}",
                event.getEventId(), event.getEventType(), event.getOrderNumber());
    }
}
