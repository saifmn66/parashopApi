package com.example.notification_service.dto;

import com.example.notification_service.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationResponseDto {
    private Long id;
    private String eventId;
    private String type;
    private String audience;
    private String recipient;
    private Long userId;
    private String subject;
    private String message;
    private Long productId;
    private String sku;
    private Long orderId;
    private String orderNumber;
    private String channel;
    private Boolean emailSent;
    private NotificationStatus status;
    private LocalDateTime createdAt;
}
