package com.example.notification_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LowStockEvent {
    private Long productId;
    private String sku;
    private Integer currentQuantity;
    private Integer lowStockThreshold;
    private String message;
    private LocalDateTime timestamp;
}
