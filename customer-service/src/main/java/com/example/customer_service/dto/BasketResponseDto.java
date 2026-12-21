package com.example.customer_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BasketResponseDto {
    private Long id;
    private Long userId;
    private int totalItems;
    private BigDecimal totalAmount;
    private List<BasketItemResponseDto> items;
    private LocalDateTime updatedAt;
}
