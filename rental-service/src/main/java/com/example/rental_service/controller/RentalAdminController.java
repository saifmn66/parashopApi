package com.example.rental_service.controller;

import com.example.rental_service.dto.*;
import com.example.rental_service.entity.RentalStatus;
import com.example.rental_service.service.RentalMaterialService;
import com.example.rental_service.service.RentalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rentals/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class RentalAdminController {

    private final RentalMaterialService materialService;
    private final RentalService rentalService;

    @GetMapping
    public ResponseEntity<List<RentalResponseDto>> listAllRentals(
            @RequestParam(required = false) RentalStatus status
    ) {
        return ResponseEntity.ok(rentalService.listAllRentals(status));
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<RentalResponseDto> approveRental(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RentalNoteRequestDto body
    ) {
        return ResponseEntity.ok(rentalService.approveRental(id, body != null ? body.getNotes() : null));
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<RentalResponseDto> rejectRental(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RentalNoteRequestDto body
    ) {
        return ResponseEntity.ok(rentalService.rejectRental(id, body != null ? body.getNotes() : null));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<RentalResponseDto> activateRental(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RentalNoteRequestDto body
    ) {
        return ResponseEntity.ok(rentalService.activateRental(id, body != null ? body.getNotes() : null));
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<RentalResponseDto> completeRental(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RentalNoteRequestDto body
    ) {
        return ResponseEntity.ok(rentalService.completeRental(id, body != null ? body.getNotes() : null));
    }

    @PostMapping("/detect-overdue")
    public ResponseEntity<Map<String, Integer>> detectOverdueRentals() {
        int updated = rentalService.detectOverdueRentals();
        return ResponseEntity.ok(Map.of("markedOverdue", updated));
    }

    @PostMapping("/materials")
    public ResponseEntity<RentalMaterialResponseDto> createMaterial(
            @Valid @RequestBody RentalMaterialRequestDto request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(materialService.createMaterial(request));
    }

    @PutMapping("/materials/{id}")
    public ResponseEntity<RentalMaterialResponseDto> updateMaterial(
            @PathVariable Long id,
            @Valid @RequestBody RentalMaterialRequestDto request
    ) {
        return ResponseEntity.ok(materialService.updateMaterial(id, request));
    }

    @DeleteMapping("/materials/{id}")
    public ResponseEntity<Void> deactivateMaterial(@PathVariable Long id) {
        materialService.deactivateMaterial(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/materials/{id}/units")
    public ResponseEntity<List<MaterialUnitResponseDto>> listUnits(@PathVariable Long id) {
        return ResponseEntity.ok(materialService.listUnits(id));
    }

    @PostMapping("/materials/{id}/units")
    public ResponseEntity<MaterialUnitResponseDto> createUnit(
            @PathVariable Long id,
            @Valid @RequestBody MaterialUnitRequestDto request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(materialService.createUnit(id, request));
    }

    @PatchMapping("/units/{unitId}")
    public ResponseEntity<MaterialUnitResponseDto> updateUnit(
            @PathVariable Long unitId,
            @Valid @RequestBody MaterialUnitRequestDto request
    ) {
        return ResponseEntity.ok(materialService.updateUnit(unitId, request));
    }
}
