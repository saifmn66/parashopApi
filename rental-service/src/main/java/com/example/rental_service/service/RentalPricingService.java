package com.example.rental_service.service;

import com.example.rental_service.entity.RentalMaterial;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
public class RentalPricingService {

    /**
     * Inclusive rental duration in days (minimum 1 day when startDate == endDate).
     */
    public long calculateDurationDays(LocalDate startDate, LocalDate endDate) {
        return ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    /**
     * Calculates total rental price (excluding refundable deposit) using tiered pricing:
     * monthly rate for each full 30-day block (when configured),
     * weekly rate for each full 7-day block (when configured),
     * and daily rate for remaining days.
     */
    public BigDecimal calculateTotalPrice(RentalMaterial material, LocalDate startDate, LocalDate endDate, int quantity) {
        long remainingDays = calculateDurationDays(startDate, endDate);
        BigDecimal unitTotal = BigDecimal.ZERO;

        if (material.getMonthlyPrice() != null && remainingDays >= 30) {
            long months = remainingDays / 30;
            unitTotal = unitTotal.add(material.getMonthlyPrice().multiply(BigDecimal.valueOf(months)));
            remainingDays = remainingDays % 30;
        }

        if (material.getWeeklyPrice() != null && remainingDays >= 7) {
            long weeks = remainingDays / 7;
            unitTotal = unitTotal.add(material.getWeeklyPrice().multiply(BigDecimal.valueOf(weeks)));
            remainingDays = remainingDays % 7;
        }

        if (remainingDays > 0) {
            unitTotal = unitTotal.add(material.getDailyPrice().multiply(BigDecimal.valueOf(remainingDays)));
        }

        return unitTotal.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Refundable deposit calculated separately from the rental cost.
     */
    public BigDecimal calculateDeposit(RentalMaterial material, int quantity) {
        return material.getDepositAmount().multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }
}
