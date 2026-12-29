package com.example.rental_service.service;

import com.example.rental_service.dto.AvailabilityResponseDto;
import com.example.rental_service.dto.RentalRequestDto;
import com.example.rental_service.dto.RentalResponseDto;
import com.example.rental_service.entity.Rental;
import com.example.rental_service.entity.RentalMaterial;
import com.example.rental_service.entity.RentalStatus;
import com.example.rental_service.exception.InsufficientAvailabilityException;
import com.example.rental_service.exception.InvalidRentalStateException;
import com.example.rental_service.exception.ResourceNotFoundException;
import com.example.rental_service.messaging.RentalEventPublisher;
import com.example.rental_service.repository.RentalMaterialRepository;
import com.example.rental_service.repository.RentalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class RentalService {

    private final RentalRepository rentalRepository;
    private final RentalMaterialRepository materialRepository;
    private final RentalPricingService pricingService;
    private final RentalEventPublisher eventPublisher;

    @Value("${app.rental.pending-expiry-hours:24}")
    private long pendingExpiryHours;

    @Transactional(readOnly = true)
    public AvailabilityResponseDto checkAvailability(
            Long materialId,
            LocalDate startDate,
            LocalDate endDate,
            int quantity
    ) {
        validateDateRange(startDate, endDate, false);
        validateQuantity(quantity);

        RentalMaterial material = materialRepository.findById(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental material not found with id: " + materialId));

        int maxOccupied = calculateMaxOccupiedQuantity(materialId, startDate, endDate, null);
        int availableQty = Math.max(0, material.getTotalQuantity() - maxOccupied);
        boolean isAvailable = Boolean.TRUE.equals(material.getActive()) && availableQty >= quantity;

        return AvailabilityResponseDto.builder()
                .materialId(material.getId())
                .materialName(material.getName())
                .startDate(startDate)
                .endDate(endDate)
                .durationDays(pricingService.calculateDurationDays(startDate, endDate))
                .totalQuantity(material.getTotalQuantity())
                .maxOccupiedQuantity(maxOccupied)
                .availableQuantity(availableQty)
                .requestedQuantity(quantity)
                .available(isAvailable)
                .estimatedRentalPrice(pricingService.calculateTotalPrice(material, startDate, endDate, quantity))
                .depositAmount(pricingService.calculateDeposit(material, quantity))
                .build();
    }

    @Transactional
    public RentalResponseDto createRental(String customerId, RentalRequestDto request) {
        validateDateRange(request.getStartDate(), request.getEndDate(), true);
        validateQuantity(request.getQuantity());

        // Acquire pessimistic write lock on the material row to serialize concurrent bookings
        RentalMaterial material = materialRepository.findByIdForUpdate(request.getMaterialId())
                .orElseThrow(() -> new ResourceNotFoundException("Rental material not found with id: " + request.getMaterialId()));

        if (!Boolean.TRUE.equals(material.getActive())) {
            throw new InvalidRentalStateException("Rental material '" + material.getName() + "' is not currently available for rental");
        }

        int maxOccupied = calculateMaxOccupiedQuantity(material.getId(), request.getStartDate(), request.getEndDate(), null);
        int availableQty = material.getTotalQuantity() - maxOccupied;
        if (availableQty < request.getQuantity()) {
            throw new InsufficientAvailabilityException(String.format(
                    "Insufficient availability for '%s' between %s and %s: requested %d, available %d",
                    material.getName(), request.getStartDate(), request.getEndDate(),
                    request.getQuantity(), Math.max(0, availableQty)));
        }

        BigDecimal totalPrice = pricingService.calculateTotalPrice(
                material, request.getStartDate(), request.getEndDate(), request.getQuantity());
        BigDecimal depositAmount = pricingService.calculateDeposit(material, request.getQuantity());

        Rental rental = Rental.builder()
                .customerId(customerId)
                .material(material)
                .quantity(request.getQuantity())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .dailyPriceAtBooking(material.getDailyPrice())
                .totalPrice(totalPrice)
                .depositAmount(depositAmount)
                .status(RentalStatus.PENDING)
                .notes(request.getNotes())
                .expiresAt(LocalDateTime.now().plusHours(pendingExpiryHours))
                .build();

        Rental saved = rentalRepository.save(rental);
        eventPublisher.publish("CREATED", saved,
                String.format("New rental request #%d created for %dx %s (%s to %s)",
                        saved.getId(), saved.getQuantity(), material.getName(),
                        saved.getStartDate(), saved.getEndDate()));

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<RentalResponseDto> getMyRentals(String customerId) {
        return rentalRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public RentalResponseDto getRentalById(Long rentalId, String requesterId, boolean isAdmin) {
        Rental rental = findRentalOrThrow(rentalId);
        if (!isAdmin && !rental.getCustomerId().equals(requesterId)) {
            throw new AccessDeniedException("You are not authorized to access this rental");
        }
        return toDto(rental);
    }

    @Transactional
    public RentalResponseDto cancelRental(Long rentalId, String requesterId, boolean isAdmin, String notes) {
        Rental rental = findRentalOrThrow(rentalId);
        if (!isAdmin && !rental.getCustomerId().equals(requesterId)) {
            throw new AccessDeniedException("You are not authorized to cancel this rental");
        }
        if (rental.getStatus() != RentalStatus.PENDING && rental.getStatus() != RentalStatus.CONFIRMED) {
            throw new InvalidRentalStateException(
                    "Only PENDING or CONFIRMED rentals can be cancelled (current status: " + rental.getStatus() + ")");
        }

        rental.setStatus(RentalStatus.CANCELLED);
        rental.setExpiresAt(null);
        appendNotes(rental, notes);

        Rental saved = rentalRepository.save(rental);
        eventPublisher.publish("CANCELLED", saved, "Rental #" + saved.getId() + " was cancelled");
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<RentalResponseDto> listAllRentals(RentalStatus status) {
        List<Rental> rentals = (status != null)
                ? rentalRepository.findByStatusWithMaterialOrderByCreatedAtDesc(status)
                : rentalRepository.findAllWithMaterialOrderByCreatedAtDesc();
        return rentals.stream().map(this::toDto).toList();
    }

    @Transactional
    public RentalResponseDto approveRental(Long rentalId, String notes) {
        Rental rental = findRentalOrThrow(rentalId);
        if (rental.getStatus() != RentalStatus.PENDING) {
            throw new InvalidRentalStateException(
                    "Only PENDING rentals can be approved (current status: " + rental.getStatus() + ")");
        }

        // Lock material row and re-verify availability (handles expired PENDING holds)
        RentalMaterial material = materialRepository.findByIdForUpdate(rental.getMaterial().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Rental material not found"));

        int maxOccupied = calculateMaxOccupiedQuantity(
                material.getId(), rental.getStartDate(), rental.getEndDate(), rental.getId());
        int availableQty = material.getTotalQuantity() - maxOccupied;
        if (availableQty < rental.getQuantity()) {
            throw new InsufficientAvailabilityException(String.format(
                    "Cannot approve rental #%d: requested %d, available %d between %s and %s",
                    rental.getId(), rental.getQuantity(), Math.max(0, availableQty),
                    rental.getStartDate(), rental.getEndDate()));
        }

        rental.setStatus(RentalStatus.CONFIRMED);
        rental.setExpiresAt(null);
        appendNotes(rental, notes);

        Rental saved = rentalRepository.save(rental);
        eventPublisher.publish("CONFIRMED", saved, "Rental #" + saved.getId() + " has been approved");
        return toDto(saved);
    }

    @Transactional
    public RentalResponseDto rejectRental(Long rentalId, String notes) {
        Rental rental = findRentalOrThrow(rentalId);
        if (rental.getStatus() != RentalStatus.PENDING) {
            throw new InvalidRentalStateException(
                    "Only PENDING rentals can be rejected (current status: " + rental.getStatus() + ")");
        }

        rental.setStatus(RentalStatus.REJECTED);
        rental.setExpiresAt(null);
        appendNotes(rental, notes);

        Rental saved = rentalRepository.save(rental);
        eventPublisher.publish("REJECTED", saved, "Rental #" + saved.getId() + " has been rejected");
        return toDto(saved);
    }

    @Transactional
    public RentalResponseDto activateRental(Long rentalId, String notes) {
        Rental rental = findRentalOrThrow(rentalId);
        if (rental.getStatus() != RentalStatus.CONFIRMED) {
            throw new InvalidRentalStateException(
                    "Only CONFIRMED rentals can be activated (current status: " + rental.getStatus() + ")");
        }

        rental.setStatus(RentalStatus.ACTIVE);
        appendNotes(rental, notes);

        Rental saved = rentalRepository.save(rental);
        eventPublisher.publish("ACTIVATED", saved, "Rental #" + saved.getId() + " is now ACTIVE (equipment handed over)");
        return toDto(saved);
    }

    @Transactional
    public RentalResponseDto completeRental(Long rentalId, String notes) {
        Rental rental = findRentalOrThrow(rentalId);
        if (rental.getStatus() != RentalStatus.ACTIVE && rental.getStatus() != RentalStatus.OVERDUE) {
            throw new InvalidRentalStateException(
                    "Only ACTIVE or OVERDUE rentals can be completed (current status: " + rental.getStatus() + ")");
        }

        rental.setStatus(RentalStatus.COMPLETED);
        appendNotes(rental, notes);

        Rental saved = rentalRepository.save(rental);
        eventPublisher.publish("COMPLETED", saved, "Rental #" + saved.getId() + " has been completed (equipment returned)");
        return toDto(saved);
    }

    @Transactional
    public int detectOverdueRentals() {
        LocalDate today = LocalDate.now();
        List<Rental> overdue = rentalRepository.findActiveRentalsPastEndDate(today);
        for (Rental rental : overdue) {
            rental.setStatus(RentalStatus.OVERDUE);
            rentalRepository.save(rental);
            eventPublisher.publish("OVERDUE", rental,
                    "Rental #" + rental.getId() + " is OVERDUE (end date was " + rental.getEndDate() + ")");
        }
        if (!overdue.isEmpty()) {
            log.info("Marked {} active rental(s) as OVERDUE", overdue.size());
        }
        return overdue.size();
    }

    /**
     * Sweep-line calculation of the peak concurrent occupied quantity on any single day
     * within [startDate, endDate]. Non-overlapping bookings inside the range do NOT add up.
     */
    int calculateMaxOccupiedQuantity(Long materialId, LocalDate startDate, LocalDate endDate, Long excludeRentalId) {
        List<Rental> overlapping = rentalRepository.findOverlappingOccupyingRentals(
                materialId, startDate, endDate, LocalDateTime.now(), excludeRentalId);
        if (overlapping.isEmpty()) {
            return 0;
        }

        Map<LocalDate, Integer> deltas = new TreeMap<>();
        for (Rental r : overlapping) {
            LocalDate effectiveStart = r.getStartDate().isBefore(startDate) ? startDate : r.getStartDate();
            LocalDate effectiveEnd = r.getEndDate().isAfter(endDate) ? endDate : r.getEndDate();
            deltas.merge(effectiveStart, r.getQuantity(), Integer::sum);
            deltas.merge(effectiveEnd.plusDays(1), -r.getQuantity(), Integer::sum);
        }

        int current = 0;
        int max = 0;
        for (int delta : deltas.values()) {
            current += delta;
            if (current > max) {
                max = current;
            }
        }
        return max;
    }

    private Rental findRentalOrThrow(Long rentalId) {
        return rentalRepository.findByIdWithMaterial(rentalId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental not found with id: " + rentalId));
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate, boolean mustNotBePast) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date are required");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date cannot be before start date");
        }
        if (mustNotBePast && startDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }
    }

    private void validateQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
    }

    private void appendNotes(Rental rental, String newNote) {
        if (newNote == null || newNote.isBlank()) {
            return;
        }
        String existing = rental.getNotes();
        String combined = (existing == null || existing.isBlank())
                ? newNote.trim()
                : existing + "\n" + newNote.trim();
        if (combined.length() > 1000) {
            combined = combined.substring(0, 1000);
        }
        rental.setNotes(combined);
    }

    private RentalResponseDto toDto(Rental r) {
        return RentalResponseDto.builder()
                .id(r.getId())
                .customerId(r.getCustomerId())
                .materialId(r.getMaterial().getId())
                .materialName(r.getMaterial().getName())
                .materialImageUrl(r.getMaterial().getImageUrl())
                .quantity(r.getQuantity())
                .startDate(r.getStartDate())
                .endDate(r.getEndDate())
                .durationDays(pricingService.calculateDurationDays(r.getStartDate(), r.getEndDate()))
                .dailyPriceAtBooking(r.getDailyPriceAtBooking())
                .totalPrice(r.getTotalPrice())
                .depositAmount(r.getDepositAmount())
                .status(r.getStatus())
                .notes(r.getNotes())
                .expiresAt(r.getExpiresAt())
                .createdAt(r.getCreatedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }
}
