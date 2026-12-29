package com.example.rental_service.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvailabilityResponseDto {
    private Long materialId;
    private String materialName;
    private LocalDate startDate;
    private LocalDate endDate;
    private long durationDays;
    private Integer totalQuantity;
    private Integer maxOccupiedQuantity;
    private Integer availableQuantity;
    private Integer requestedQuantity;
    private boolean available;
    private BigDecimal estimatedRentalPrice;
    private BigDecimal depositAmount;
}
