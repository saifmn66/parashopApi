package com.example.notification_service.service;

import com.example.notification_service.dto.LowStockEvent;
import com.example.notification_service.dto.NotificationRequestDto;
import com.example.notification_service.dto.NotificationResponseDto;
import com.example.notification_service.dto.OrderEvent;
import com.example.notification_service.entity.Notification;
import com.example.notification_service.entity.NotificationStatus;
import com.example.notification_service.exception.ResourceNotFoundException;
import com.example.notification_service.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    public static final String AUDIENCE_ADMIN = "ADMIN";
    public static final String AUDIENCE_USER = "USER";

    private final NotificationRepository notificationRepository;
    private final EmailNotificationService emailNotificationService;

    @Override
    public NotificationResponseDto createNotification(NotificationRequestDto requestDto) {
        Notification notification = Notification.builder()
                .type(requestDto.getType())
                .audience(AUDIENCE_ADMIN)
                .recipient(requestDto.getRecipient())
                .subject(requestDto.getSubject())
                .message(requestDto.getMessage())
                .productId(requestDto.getProductId())
                .sku(requestDto.getSku())
                .channel("IN_APP")
                .emailSent(false)
                .status(NotificationStatus.UNREAD)
                .build();
        return toResponseDto(notificationRepository.save(notification));
    }

    @Override
    public NotificationResponseDto createLowStockNotification(LowStockEvent event) {
        String eventId = buildLowStockEventId(event);
        if (eventId != null && notificationRepository.existsByEventIdAndAudienceIgnoreCase(eventId, AUDIENCE_ADMIN)) {
            log.info("Skipping duplicate LOW_STOCK eventId={}", eventId);
            return null;
        }

        String subject = "Low Stock Alert: " + (event.getSku() != null ? event.getSku() : "Product #" + event.getProductId());
        String message = event.getMessage() != null && !event.getMessage().isBlank()
                ? event.getMessage()
                : String.format("Product %d (SKU: %s) stock is low: %d remaining (threshold: %d)",
                event.getProductId(), event.getSku(), event.getCurrentQuantity(), event.getLowStockThreshold());

        Notification notification = Notification.builder()
                .eventId(eventId)
                .type("LOW_STOCK")
                .audience(AUDIENCE_ADMIN)
                .recipient(null) // Admin dashboard notification; no hardcoded admin email
                .subject(subject)
                .message(truncate(message, 1000))
                .productId(event.getProductId())
                .sku(event.getSku())
                .channel("IN_APP")
                .emailSent(false)
                .status(NotificationStatus.UNREAD)
                .build();
        return toResponseDto(notificationRepository.save(notification));
    }

    @Override
    public void processOrderEvent(OrderEvent event) {
        if (event == null || event.getEventType() == null) {
            log.warn("Ignoring null or invalid OrderEvent");
            return;
        }

        switch (event.getEventType()) {
            case "ORDER_CREATED" -> handleOrderCreated(event);
            case "PAYMENT_FAILED" -> handleOrderStatusOrPaymentFailed(event, true);
            case "ORDER_STATUS_CHANGED" -> handleOrderStatusOrPaymentFailed(
                    event, "CANCELLED".equalsIgnoreCase(event.getStatus()));
            default -> log.warn("Unknown order eventType={} for orderNumber={}",
                    event.getEventType(), event.getOrderNumber());
        }
    }

    private void handleOrderCreated(OrderEvent event) {
        String eventId = event.getEventId();

        // 1. Customer notification + confirmation email
        if (eventId == null || !notificationRepository.existsByEventIdAndAudienceIgnoreCase(eventId, AUDIENCE_USER)) {
            boolean sent = emailNotificationService.sendOrderConfirmationEmail(event);
            Notification userNotification = Notification.builder()
                    .eventId(eventId)
                    .type("ORDER_CREATED")
                    .audience(AUDIENCE_USER)
                    .recipient(event.getCustomerEmail())
                    .userId(event.getUserId())
                    .orderId(event.getOrderId())
                    .orderNumber(event.getOrderNumber())
                    .subject("Order Confirmation #" + event.getOrderNumber())
                    .message(truncate(String.format(
                            "Your order #%s (total: %s DT) has been placed with status %s.",
                            event.getOrderNumber(), event.getTotalAmount(), event.getStatus()), 1000))
                    .channel("EMAIL")
                    .emailSent(sent)
                    .status(NotificationStatus.UNREAD)
                    .build();
            notificationRepository.save(userNotification);
        } else {
            log.info("Skipping duplicate ORDER_CREATED USER notification for eventId={}", eventId);
        }

        // 2. Admin in-app notification (no hardcoded admin email)
        if (eventId == null || !notificationRepository.existsByEventIdAndAudienceIgnoreCase(eventId, AUDIENCE_ADMIN)) {
            Notification adminNotification = Notification.builder()
                    .eventId(eventId)
                    .type("ORDER_CREATED")
                    .audience(AUDIENCE_ADMIN)
                    .recipient(null)
                    .userId(event.getUserId())
                    .orderId(event.getOrderId())
                    .orderNumber(event.getOrderNumber())
                    .subject("New Order Placed #" + event.getOrderNumber())
                    .message(truncate(String.format(
                            "New order #%s placed by %s (%s) — total: %s DT, status: %s.",
                            event.getOrderNumber(),
                            event.getUsername() != null ? event.getUsername() : "user#" + event.getUserId(),
                            event.getCustomerEmail() != null ? event.getCustomerEmail() : "no email",
                            event.getTotalAmount(),
                            event.getStatus()), 1000))
                    .channel("IN_APP")
                    .emailSent(false)
                    .status(NotificationStatus.UNREAD)
                    .build();
            notificationRepository.save(adminNotification);
        } else {
            log.info("Skipping duplicate ORDER_CREATED ADMIN notification for eventId={}", eventId);
        }
    }

    private void handleOrderStatusOrPaymentFailed(OrderEvent event, boolean notifyAdmin) {
        String eventId = event.getEventId();
        String type = "PAYMENT_FAILED".equals(event.getEventType()) ? "PAYMENT_FAILED" : "ORDER_STATUS_CHANGED";

        // 1. Customer notification + status email
        if (eventId == null || !notificationRepository.existsByEventIdAndAudienceIgnoreCase(eventId, AUDIENCE_USER)) {
            boolean sent = emailNotificationService.sendOrderStatusEmail(event);
            Notification userNotification = Notification.builder()
                    .eventId(eventId)
                    .type(type)
                    .audience(AUDIENCE_USER)
                    .recipient(event.getCustomerEmail())
                    .userId(event.getUserId())
                    .orderId(event.getOrderId())
                    .orderNumber(event.getOrderNumber())
                    .subject("Order #" + event.getOrderNumber() + " Status: " + event.getStatus())
                    .message(truncate(String.format(
                            "Your order #%s status changed from %s to %s (total: %s DT).",
                            event.getOrderNumber(),
                            event.getPreviousStatus() != null ? event.getPreviousStatus() : "N/A",
                            event.getStatus(),
                            event.getTotalAmount()), 1000))
                    .channel("EMAIL")
                    .emailSent(sent)
                    .status(NotificationStatus.UNREAD)
                    .build();
            notificationRepository.save(userNotification);
        } else {
            log.info("Skipping duplicate {} USER notification for eventId={}", type, eventId);
        }

        // 2. Admin in-app notification for important events (PAYMENT_FAILED, CANCELLED)
        if (notifyAdmin && (eventId == null || !notificationRepository.existsByEventIdAndAudienceIgnoreCase(eventId, AUDIENCE_ADMIN))) {
            String subject = "PAYMENT_FAILED".equals(type)
                    ? "Payment Failed: Order #" + event.getOrderNumber()
                    : "Order Cancelled: #" + event.getOrderNumber();
            Notification adminNotification = Notification.builder()
                    .eventId(eventId)
                    .type(type)
                    .audience(AUDIENCE_ADMIN)
                    .recipient(null)
                    .userId(event.getUserId())
                    .orderId(event.getOrderId())
                    .orderNumber(event.getOrderNumber())
                    .subject(subject)
                    .message(truncate(String.format(
                            "Order #%s (%s) transitioned from %s to %s (total: %s DT).",
                            event.getOrderNumber(),
                            event.getUsername() != null ? event.getUsername() : "user#" + event.getUserId(),
                            event.getPreviousStatus() != null ? event.getPreviousStatus() : "N/A",
                            event.getStatus(),
                            event.getTotalAmount()), 1000))
                    .channel("IN_APP")
                    .emailSent(false)
                    .status(NotificationStatus.UNREAD)
                    .build();
            notificationRepository.save(adminNotification);
        }
    }

    private String buildLowStockEventId(LowStockEvent event) {
        if (event.getTimestamp() == null) {
            return null;
        }
        return "LOW_STOCK:" + event.getProductId() + ":" + event.getCurrentQuantity() + ":" + event.getTimestamp();
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return "";
        }
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationResponseDto getNotificationById(Long id) {
        return toResponseDto(findNotificationOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDto> getAllNotifications() {
        return notificationRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDto> getNotificationsByType(String type) {
        return notificationRepository.findByTypeIgnoreCaseOrderByCreatedAtDesc(type).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDto> getNotificationsByStatus(NotificationStatus status) {
        return notificationRepository.findByStatusOrderByCreatedAtDesc(status).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDto> getNotificationsByProductId(Long productId) {
        return notificationRepository.findByProductIdOrderByCreatedAtDesc(productId).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDto> getNotificationsByAudience(String audience) {
        return notificationRepository.findByAudienceIgnoreCaseOrderByCreatedAtDesc(audience).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDto> getNotificationsByUserId(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDto> getNotificationsByRecipient(String recipient) {
        return notificationRepository.findByRecipientIgnoreCaseOrderByCreatedAtDesc(recipient).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    public NotificationResponseDto markAsRead(Long id) {
        Notification notification = findNotificationOrThrow(id);
        notification.setStatus(NotificationStatus.READ);
        return toResponseDto(notificationRepository.save(notification));
    }

    @Override
    public void deleteNotification(Long id) {
        Notification notification = findNotificationOrThrow(id);
        notificationRepository.delete(notification);
    }

    private Notification findNotificationOrThrow(Long id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));
    }

    private NotificationResponseDto toResponseDto(Notification notification) {
        return NotificationResponseDto.builder()
                .id(notification.getId())
                .eventId(notification.getEventId())
                .type(notification.getType())
                .audience(notification.getAudience())
                .recipient(notification.getRecipient())
                .userId(notification.getUserId())
                .subject(notification.getSubject())
                .message(notification.getMessage())
                .productId(notification.getProductId())
                .sku(notification.getSku())
                .orderId(notification.getOrderId())
                .orderNumber(notification.getOrderNumber())
                .channel(notification.getChannel())
                .emailSent(notification.getEmailSent())
                .status(notification.getStatus())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
