package com.example.rental_service.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OverdueRentalScheduler {

    private final RentalService rentalService;

    @Scheduled(cron = "${app.rental.overdue-check-cron:0 0 1 * * *}")
    public void runOverdueCheck() {
        int count = rentalService.detectOverdueRentals();
        log.debug("Scheduled overdue rental check completed: {} rental(s) updated", count);
    }
}
