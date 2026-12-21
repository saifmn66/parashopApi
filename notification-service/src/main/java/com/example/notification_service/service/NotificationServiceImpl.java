package com.example.notification_service.service;

import com.example.notification_service.dto.LowStockEvent;
import com.example.notification_service.dto.NotificationRequestDto;
import com.example.notification_service.dto.NotificationResponseDto;
import com.example.notification_service.entity.Notification;
import com.example.notification_service.entity.NotificationStatus;
import com.example.notification_service.exception.ResourceNotFoundException;
import com.example.notification_service.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    @Override
    public NotificationResponseDto createNotification(NotificationRequestDto requestDto) {
        Notification notification = Notification.builder()
                .type(requestDto.getType())
                .recipient(requestDto.getRecipient())
                .subject(requestDto.getSubject())
                .message(requestDto.getMessage())
                .productId(requestDto.getProductId())
                .sku(requestDto.getSku())
                .status(NotificationStatus.UNREAD)
                .build();
        return toResponseDto(notificationRepository.save(notification));
    }

    @Override
    public NotificationResponseDto createLowStockNotification(LowStockEvent event) {
        String subject = "Low Stock Alert: " + (event.getSku() != null ? event.getSku() : "Product #" + event.getProductId());
        String message = event.getMessage() != null && !event.getMessage().isBlank()
                ? event.getMessage()
                : String.format("Product %d (SKU: %s) stock is low: %d remaining (threshold: %d)",
                event.getProductId(), event.getSku(), event.getCurrentQuantity(), event.getLowStockThreshold());

        Notification notification = Notification.builder()
                .type("LOW_STOCK")
                .recipient("inventory-admin@parashop.local")
                .subject(subject)
                .message(message)
                .productId(event.getProductId())
                .sku(event.getSku())
                .status(NotificationStatus.UNREAD)
                .build();
        return toResponseDto(notificationRepository.save(notification));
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
                .type(notification.getType())
                .recipient(notification.getRecipient())
                .subject(notification.getSubject())
                .message(notification.getMessage())
                .productId(notification.getProductId())
                .sku(notification.getSku())
                .status(notification.getStatus())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
