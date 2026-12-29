package com.example.rental_service.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RentalMaterialRequestDto {

    @NotBlank(message = "Material name is required")
    @Size(max = 150, message = "Material name must not exceed 150 characters")
    private String name;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;

    @Size(max = 100, message = "Brand must not exceed 100 characters")
    private String brand;

    @NotBlank(message = "Category is required")
    @Size(max = 100, message = "Category must not exceed 100 characters")
    private String category;

    @Size(max = 500, message = "Image URL must not exceed 500 characters")
    private String imageUrl;

    @NotNull(message = "Daily price is required")
    @DecimalMin(value = "0.01", message = "Daily price must be greater than 0")
    private BigDecimal dailyPrice;

    @DecimalMin(value = "0.01", message = "Weekly price must be greater than 0")
    private BigDecimal weeklyPrice;

    @DecimalMin(value = "0.01", message = "Monthly price must be greater than 0")
    private BigDecimal monthlyPrice;

    @NotNull(message = "Deposit amount is required")
    @DecimalMin(value = "0.00", message = "Deposit amount must be non-negative")
    private BigDecimal depositAmount;

    @NotNull(message = "Total quantity is required")
    @Min(value = 1, message = "Total quantity must be at least 1")
    private Integer totalQuantity;

    private Boolean active;
}
