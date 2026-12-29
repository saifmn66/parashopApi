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
public class RentalEvent {
    private String eventType;
    private Long rentalId;
    private String customerId;
    private Long materialId;
    private String materialName;
    private Integer quantity;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalPrice;
    private BigDecimal depositAmount;
    private RentalStatus status;
    private String message;
    private LocalDateTime timestamp;
}
