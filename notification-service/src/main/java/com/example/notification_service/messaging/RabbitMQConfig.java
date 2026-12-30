package com.example.notification_service.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.amqp.support.converter.JacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ consumer topology for ParaShop notifications:
 * - Topic Exchange {@code parashop.exchange} (durable)
 * - Dead Letter Exchange {@code parashop.dlx} (durable)
 * - Durable order & inventory notification queues with DLQs and retry handling
 * - Backward-compatible legacy {@code parashop.notification.queue} binding
 */
@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange:parashop.exchange}")
    private String exchangeName;

    @Value("${app.rabbitmq.dlx:parashop.dlx}")
    private String dlxName;

    @Value("${app.rabbitmq.order-queue:order.notification.queue}")
    private String orderQueueName;

    @Value("${app.rabbitmq.order-routing-key:order.#}")
    private String orderRoutingKey;

    @Value("${app.rabbitmq.order-dlq:order.notification.dlq}")
    private String orderDlqName;

    @Value("${app.rabbitmq.inventory-queue:inventory.notification.queue}")
    private String inventoryQueueName;

    @Value("${app.rabbitmq.inventory-routing-key:inventory.#}")
    private String inventoryRoutingKey;

    @Value("${app.rabbitmq.inventory-dlq:inventory.notification.dlq}")
    private String inventoryDlqName;

    // Legacy exchange/queue kept for backward compatibility
    @Value("${app.rabbitmq.legacy-exchange:parashop.notification.exchange}")
    private String legacyExchangeName;

    @Value("${app.rabbitmq.queue:parashop.notification.queue}")
    private String legacyQueueName;

    @Value("${app.rabbitmq.routing-key:notification.#}")
    private String legacyRoutingKey;

    // ---------- Exchanges ----------

    @Bean
    public TopicExchange parashopExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(dlxName, true, false);
    }

    @Bean
    public TopicExchange legacyNotificationExchange() {
        return new TopicExchange(legacyExchangeName, true, false);
    }

    // ---------- Order Notification Queue + DLQ ----------

    @Bean
    public Queue orderNotificationQueue() {
        return QueueBuilder.durable(orderQueueName)
                .deadLetterExchange(dlxName)
                .deadLetterRoutingKey(orderDlqName)
                .build();
    }

    @Bean
    public Queue orderNotificationDlq() {
        return QueueBuilder.durable(orderDlqName).build();
    }

    @Bean
    public Binding orderNotificationBinding(Queue orderNotificationQueue, TopicExchange parashopExchange) {
        return BindingBuilder.bind(orderNotificationQueue).to(parashopExchange).with(orderRoutingKey);
    }

    @Bean
    public Binding orderNotificationDlqBinding(Queue orderNotificationDlq, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(orderNotificationDlq).to(deadLetterExchange).with(orderDlqName);
    }

    // ---------- Inventory Notification Queue + DLQ ----------

    @Bean
    public Queue inventoryNotificationQueue() {
        return QueueBuilder.durable(inventoryQueueName)
                .deadLetterExchange(dlxName)
                .deadLetterRoutingKey(inventoryDlqName)
                .build();
    }

    @Bean
    public Queue inventoryNotificationDlq() {
        return QueueBuilder.durable(inventoryDlqName).build();
    }

    @Bean
    public Binding inventoryNotificationBinding(Queue inventoryNotificationQueue, TopicExchange parashopExchange) {
        return BindingBuilder.bind(inventoryNotificationQueue).to(parashopExchange).with(inventoryRoutingKey);
    }

    @Bean
    public Binding inventoryNotificationDlqBinding(Queue inventoryNotificationDlq, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(inventoryNotificationDlq).to(deadLetterExchange).with(inventoryDlqName);
    }

    // ---------- Legacy Notification Queue ----------

    @Bean
    public Queue notificationQueue() {
        return new Queue(legacyQueueName, true);
    }

    @Bean
    public Binding notificationBinding(Queue notificationQueue, TopicExchange legacyNotificationExchange) {
        return BindingBuilder.bind(notificationQueue).to(legacyNotificationExchange).with(legacyRoutingKey);
    }

    // ---------- Serialization & Retry Container Factory ----------

    @Bean
    public MessageConverter jsonMessageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        converter.setTypePrecedence(JacksonJavaTypeMapper.TypePrecedence.INFERRED);
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            MessageConverter jsonMessageConverter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter);
        factory.setDefaultRequeueRejected(false);
        factory.setAdviceChain(RetryInterceptorBuilder.stateless()
                .maxRetries(2)
                .backOffOptions(1000L, 2.0, 5000L)
                .recoverer(new RejectAndDontRequeueRecoverer())
                .build());
        return factory;
    }
}
