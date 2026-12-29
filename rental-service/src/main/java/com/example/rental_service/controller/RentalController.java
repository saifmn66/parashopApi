package com.example.rental_service.controller;

import com.example.rental_service.dto.AvailabilityResponseDto;
import com.example.rental_service.dto.RentalMaterialResponseDto;
import com.example.rental_service.dto.RentalNoteRequestDto;
import com.example.rental_service.dto.RentalRequestDto;
import com.example.rental_service.dto.RentalResponseDto;
import com.example.rental_service.service.RentalMaterialService;
import com.example.rental_service.service.RentalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/rentals")
@RequiredArgsConstructor
public class RentalController {

    private final RentalMaterialService materialService;
    private final RentalService rentalService;

    @GetMapping("/materials")
    public ResponseEntity<List<RentalMaterialResponseDto>> listMaterials(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            Authentication authentication
    ) {
        boolean canIncludeInactive = includeInactive && isAdmin(authentication);
        return ResponseEntity.ok(materialService.listMaterials(category, search, canIncludeInactive));
    }

    @GetMapping("/materials/{id}")
    public ResponseEntity<RentalMaterialResponseDto> getMaterial(@PathVariable Long id) {
        return ResponseEntity.ok(materialService.getMaterialById(id));
    }

    @GetMapping("/materials/{id}/availability")
    public ResponseEntity<AvailabilityResponseDto> checkAvailability(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "1") int quantity
    ) {
        return ResponseEntity.ok(rentalService.checkAvailability(id, startDate, endDate, quantity));
    }

    @PostMapping
    public ResponseEntity<RentalResponseDto> createRental(
            @Valid @RequestBody RentalRequestDto request,
            Authentication authentication
    ) {
        String customerId = extractCustomerId(authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rentalService.createRental(customerId, request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<RentalResponseDto>> getMyRentals(Authentication authentication) {
        String customerId = extractCustomerId(authentication);
        return ResponseEntity.ok(rentalService.getMyRentals(customerId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RentalResponseDto> getRentalById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        String requesterId = extractCustomerId(authentication);
        return ResponseEntity.ok(rentalService.getRentalById(id, requesterId, isAdmin(authentication)));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<RentalResponseDto> cancelRental(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RentalNoteRequestDto body,
            Authentication authentication
    ) {
        String requesterId = extractCustomerId(authentication);
        String notes = body != null ? body.getNotes() : null;
        return ResponseEntity.ok(rentalService.cancelRental(id, requesterId, isAdmin(authentication), notes));
    }

    private String extractCustomerId(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof Jwt jwt) {
            String sub = jwt.getSubject();
            if (sub != null && !sub.isBlank()) {
                return sub;
            }
        }
        String name = authentication.getName();
        if (name != null && !name.isBlank()) {
            return name;
        }
        throw new AccessDeniedException("Unable to determine authenticated customer ID");
    }

    private boolean isAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
