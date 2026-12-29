package com.example.rental_service;

import com.example.rental_service.entity.RentalMaterial;
import com.example.rental_service.service.RentalPricingService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RentalPricingServiceTest {

    private final RentalPricingService pricingService = new RentalPricingService();

    private RentalMaterial sampleMaterial() {
        return RentalMaterial.builder()
                .name("Fauteuil roulant manuel")
                .dailyPrice(new BigDecimal("15.00"))
                .weeklyPrice(new BigDecimal("90.00"))
                .monthlyPrice(new BigDecimal("320.00"))
                .depositAmount(new BigDecimal("150.00"))
                .totalQuantity(20)
                .active(true)
                .build();
    }

    @Test
    void shouldCalculateDailyPricingForShortRental() {
        LocalDate start = LocalDate.of(2026, 6, 1);
        LocalDate end = LocalDate.of(2026, 6, 3); // 3 days inclusive
        assertEquals(3, pricingService.calculateDurationDays(start, end));
        assertEquals(new BigDecimal("90.00"), pricingService.calculateTotalPrice(sampleMaterial(), start, end, 2));
        assertEquals(new BigDecimal("300.00"), pricingService.calculateDeposit(sampleMaterial(), 2));
    }

    @Test
    void shouldApplyWeeklyPricingWhenSevenDaysOrMore() {
        LocalDate start = LocalDate.of(2026, 6, 1);
        LocalDate end = LocalDate.of(2026, 6, 9); // 9 days = 1 week + 2 days
        // 90 + 2 * 15 = 120
        assertEquals(new BigDecimal("120.00"), pricingService.calculateTotalPrice(sampleMaterial(), start, end, 1));
    }

    @Test
    void shouldApplyMonthlyWeeklyAndDailyPricingCombined() {
        LocalDate start = LocalDate.of(2026, 6, 1);
        LocalDate end = LocalDate.of(2026, 7, 9); // 39 days = 1 month (30) + 1 week (7) + 2 days
        // 320 + 90 + 2 * 15 = 440
        assertEquals(new BigDecimal("440.00"), pricingService.calculateTotalPrice(sampleMaterial(), start, end, 1));
    }
}
