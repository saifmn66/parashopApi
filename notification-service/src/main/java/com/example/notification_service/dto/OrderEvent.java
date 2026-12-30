package com.example.notification_service.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderEvent {
    private String eventId;
    private String eventType;
    private Long orderId;
    private String orderNumber;
    private Long userId;
    private String username;
    private String customerEmail;
    private String previousStatus;
    private String status;
    private BigDecimal totalAmount;
    private String shippingAddress;
    private String shippingCity;
    private String reason;
    private List<OrderItemEvent> items;
    private LocalDateTime occurredAt;
}
