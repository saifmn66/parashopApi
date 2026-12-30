package com.example.notification_service;

import com.example.notification_service.dto.LowStockEvent;
import com.example.notification_service.dto.OrderEvent;
import com.example.notification_service.dto.OrderItemEvent;
import com.example.notification_service.entity.Notification;
import com.example.notification_service.repository.NotificationRepository;
import com.example.notification_service.service.EmailNotificationService;
import com.example.notification_service.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class OrderNotificationWorkflowIntegrationTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @MockitoSpyBean
    private EmailNotificationService emailNotificationService;

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();
    }

    @Test
    void orderCreatedCreatesUserEmailAndAdminInAppNotificationIdempotently() {
        String eventId = UUID.randomUUID().toString();
        OrderEvent event = OrderEvent.builder()
                .eventId(eventId)
                .eventType("ORDER_CREATED")
                .orderId(101L)
                .orderNumber("CMD-TEST001")
                .userId(42L)
                .username("amal")
                .customerEmail("amal@example.com")
                .status("PENDING")
                .totalAmount(new BigDecimal("149.50"))
                .shippingAddress("12 Rue de la Paix")
                .shippingCity("Tunis")
                .items(List.of(
                        OrderItemEvent.builder()
                                .productId(1L)
                                .productName("Vitamin C Serum 30ml")
                                .quantity(2)
                                .unitPrice(new BigDecimal("74.75"))
                                .subtotal(new BigDecimal("149.50"))
                                .build()
                ))
                .occurredAt(LocalDateTime.now())
                .build();

        // Process event twice to verify idempotency
        notificationService.processOrderEvent(event);
        notificationService.processOrderEvent(event);

        List<Notification> userNotifs = notificationRepository.findByAudienceIgnoreCaseOrderByCreatedAtDesc("USER");
        List<Notification> adminNotifs = notificationRepository.findByAudienceIgnoreCaseOrderByCreatedAtDesc("ADMIN");

        assertEquals(1, userNotifs.size());
        assertEquals("amal@example.com", userNotifs.get(0).getRecipient());
        assertEquals("EMAIL", userNotifs.get(0).getChannel());
        assertTrue(userNotifs.get(0).getEmailSent());
        assertEquals("CMD-TEST001", userNotifs.get(0).getOrderNumber());

        assertEquals(1, adminNotifs.size());
        assertNull(adminNotifs.get(0).getRecipient(), "Admin email must not be hardcoded");
        assertEquals("IN_APP", adminNotifs.get(0).getChannel());
        assertEquals("ORDER_CREATED", adminNotifs.get(0).getType());

        // Email sent exactly once despite duplicate delivery
        verify(emailNotificationService, times(1)).sendOrderConfirmationEmail(any(OrderEvent.class));
    }

    @Test
    void orderStatusChangedAndPaymentFailedNotifyProperAudiences() {
        OrderEvent paid = OrderEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("ORDER_STATUS_CHANGED")
                .orderId(102L)
                .orderNumber("CMD-TEST002")
                .userId(42L)
                .username("amal")
                .customerEmail("amal@example.com")
                .previousStatus("PENDING")
                .status("PAID")
                .totalAmount(new BigDecimal("80.00"))
                .occurredAt(LocalDateTime.now())
                .build();

        notificationService.processOrderEvent(paid);
        assertEquals(1, notificationRepository.findByAudienceIgnoreCaseOrderByCreatedAtDesc("USER").size());
        assertEquals(0, notificationRepository.findByAudienceIgnoreCaseOrderByCreatedAtDesc("ADMIN").size());

        OrderEvent failed = OrderEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("PAYMENT_FAILED")
                .orderId(102L)
                .orderNumber("CMD-TEST002")
                .userId(42L)
                .username("amal")
                .customerEmail("amal@example.com")
                .previousStatus("PENDING")
                .status("PAYMENT_FAILED")
                .totalAmount(new BigDecimal("80.00"))
                .occurredAt(LocalDateTime.now())
                .build();

        notificationService.processOrderEvent(failed);
        assertEquals(2, notificationRepository.findByAudienceIgnoreCaseOrderByCreatedAtDesc("USER").size());
        assertEquals(1, notificationRepository.findByAudienceIgnoreCaseOrderByCreatedAtDesc("ADMIN").size());
    }

    @Test
    void lowStockCreatesAdminInAppNotificationWithoutHardcodedEmail() {
        LowStockEvent lowStock = LowStockEvent.builder()
                .productId(7L)
                .sku("PARA-SUN-50")
                .currentQuantity(2)
                .lowStockThreshold(5)
                .message("Low stock alert for PARA-SUN-50")
                .timestamp(LocalDateTime.now())
                .build();

        notificationService.createLowStockNotification(lowStock);
        notificationService.createLowStockNotification(lowStock); // duplicate

        List<Notification> admins = notificationRepository.findByAudienceIgnoreCaseOrderByCreatedAtDesc("ADMIN");
        assertEquals(1, admins.size());
        assertEquals("LOW_STOCK", admins.get(0).getType());
        assertNull(admins.get(0).getRecipient());
        assertEquals("IN_APP", admins.get(0).getChannel());
    }
}
