package com.example.rental_service.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ configuration publishing rental lifecycle events to the shared
 * ParaShop notification topic exchange using the {@code rental.*} routing prefix,
 * bound to a dedicated queue so existing {@code notification.#} consumers are unaffected.
 */
@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange:parashop.notification.exchange}")
    private String exchangeName;

    @Value("${app.rabbitmq.rental-queue:parashop.rental.notification.queue}")
    private String rentalQueueName;

    @Value("${app.rabbitmq.routing-key-prefix:rental}")
    private String routingKeyPrefix;

    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue rentalNotificationQueue() {
        return new Queue(rentalQueueName, true);
    }

    @Bean
    public Binding rentalNotificationBinding(Queue rentalNotificationQueue, TopicExchange notificationExchange) {
        return BindingBuilder.bind(rentalNotificationQueue)
                .to(notificationExchange)
                .with(routingKeyPrefix + ".#");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
