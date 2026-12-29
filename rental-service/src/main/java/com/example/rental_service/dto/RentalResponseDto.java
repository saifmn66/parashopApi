package com.example.rental_service.dto;

import com.example.rental_service.entity.RentalStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RentalResponseDto {
    private Long id;
    private String customerId;
    private Long materialId;
    private String materialName;
    private String materialImageUrl;
    private Integer quantity;
    private LocalDate startDate;
    private LocalDate endDate;
    private long durationDays;
    private BigDecimal dailyPriceAtBooking;
    private BigDecimal totalPrice;
    private BigDecimal depositAmount;
    private RentalStatus status;
    private String notes;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
