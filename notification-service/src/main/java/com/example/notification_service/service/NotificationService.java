package com.example.notification_service.service;

import com.example.notification_service.dto.LowStockEvent;
import com.example.notification_service.dto.NotificationRequestDto;
import com.example.notification_service.dto.NotificationResponseDto;
import com.example.notification_service.dto.OrderEvent;
import com.example.notification_service.entity.NotificationStatus;

import java.util.List;

public interface NotificationService {

    NotificationResponseDto createNotification(NotificationRequestDto requestDto);

    NotificationResponseDto createLowStockNotification(LowStockEvent event);

    void processOrderEvent(OrderEvent event);

    NotificationResponseDto getNotificationById(Long id);

    List<NotificationResponseDto> getAllNotifications();

    List<NotificationResponseDto> getNotificationsByType(String type);

    List<NotificationResponseDto> getNotificationsByStatus(NotificationStatus status);

    List<NotificationResponseDto> getNotificationsByProductId(Long productId);

    List<NotificationResponseDto> getNotificationsByAudience(String audience);

    List<NotificationResponseDto> getNotificationsByUserId(Long userId);

    List<NotificationResponseDto> getNotificationsByRecipient(String recipient);

    NotificationResponseDto markAsRead(Long id);

    void deleteNotification(Long id);
}
