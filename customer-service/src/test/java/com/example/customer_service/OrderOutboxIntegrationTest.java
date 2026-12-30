package com.example.customer_service;

import com.example.customer_service.dto.OrderResponseDto;
import com.example.customer_service.dto.PlaceOrderRequestDto;
import com.example.customer_service.entity.*;
import com.example.customer_service.messaging.OrderEventPublisher;
import com.example.customer_service.messaging.OutboxPublisherScheduler;
import com.example.customer_service.repository.BasketRepository;
import com.example.customer_service.repository.OrderRepository;
import com.example.customer_service.repository.OutboxEventRepository;
import com.example.customer_service.repository.UserRepository;
import com.example.customer_service.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class OrderOutboxIntegrationTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BasketRepository basketRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @MockitoBean
    private OrderEventPublisher orderEventPublisher;

    private User user;

    @BeforeEach
    void setUp() {
        outboxEventRepository.deleteAll();
        orderRepository.deleteAll();
        basketRepository.deleteAll();
        userRepository.deleteAll();

        user = userRepository.save(User.builder()
                .username("outbox_user")
                .email("outbox@example.com")
                .password("encoded")
                .fullName("Outbox User")
                .role(UserRole.USER)
                .active(true)
                .build());

        Basket basket = Basket.builder().user(user).build();
        BasketItem item = BasketItem.builder()
                .basket(basket)
                .productId(10L)
                .productName("Gel Nettoyant")
                .unitPrice(new BigDecimal("35.00"))
                .quantity(2)
                .build();
        basket.getItems().add(item);
        basketRepository.save(basket);
    }

    @Test
    void placingOrderAndChangingStatusEnqueuesOutboxEventsAndSchedulerRelaysThem() {
        OrderResponseDto order = orderService.placeOrderFromBasket(
                user.getId(),
                PlaceOrderRequestDto.builder()
                        .shippingAddress("10 Avenue Habib Bourguiba")
                        .shippingCity("Tunis")
                        .build()
        );

        List<OutboxEvent> afterCreate = outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        assertEquals(1, afterCreate.size());
        OutboxEvent createdEvt = afterCreate.get(0);
        assertEquals("ORDER_CREATED", createdEvt.getEventType());
        assertEquals("order.created", createdEvt.getRoutingKey());
        assertEquals("parashop.exchange", createdEvt.getExchangeName());
        assertTrue(createdEvt.getPayload().contains("outbox@example.com"));
        assertTrue(createdEvt.getPayload().contains(order.getOrderNumber()));

        // Relay via scheduler
        OutboxPublisherScheduler scheduler = new OutboxPublisherScheduler(outboxEventRepository, orderEventPublisher);
        scheduler.publishPendingEvents();

        verify(orderEventPublisher).publishRawJson(
                eq("parashop.exchange"),
                eq("order.created"),
                eq(createdEvt.getEventId()),
                eq("ORDER_CREATED"),
                eq(createdEvt.getPayload())
        );
        assertEquals(OutboxStatus.SENT, outboxEventRepository.findById(createdEvt.getId()).orElseThrow().getStatus());

        // Update status -> PAID
        orderService.updateOrderStatus(order.getId(), OrderStatus.PAID);
        List<OutboxEvent> afterPaid = outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        assertEquals(1, afterPaid.size());
        assertEquals("ORDER_STATUS_CHANGED", afterPaid.get(0).getEventType());
        assertEquals("order.status.paid", afterPaid.get(0).getRoutingKey());

        // Update status -> PAYMENT_FAILED
        orderService.updateOrderStatus(order.getId(), OrderStatus.PAYMENT_FAILED);
        List<OutboxEvent> afterFailed = outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        assertEquals(2, afterFailed.size());
        assertEquals("PAYMENT_FAILED", afterFailed.get(1).getEventType());
        assertEquals("order.payment.failed", afterFailed.get(1).getRoutingKey());
    }
}
