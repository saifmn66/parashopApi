package com.example.rental_service.service;

import com.example.rental_service.dto.MaterialUnitRequestDto;
import com.example.rental_service.dto.MaterialUnitResponseDto;
import com.example.rental_service.dto.RentalMaterialRequestDto;
import com.example.rental_service.dto.RentalMaterialResponseDto;
import com.example.rental_service.entity.MaterialUnitStatus;
import com.example.rental_service.entity.RentalMaterial;
import com.example.rental_service.entity.RentalMaterialUnit;
import com.example.rental_service.exception.DuplicateResourceException;
import com.example.rental_service.exception.ResourceNotFoundException;
import com.example.rental_service.repository.RentalMaterialRepository;
import com.example.rental_service.repository.RentalMaterialUnitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RentalMaterialService {

    private final RentalMaterialRepository materialRepository;
    private final RentalMaterialUnitRepository unitRepository;

    public List<RentalMaterialResponseDto> listMaterials(String category, String search, boolean includeInactive) {
        List<RentalMaterial> materials;
        if (includeInactive) {
            materials = materialRepository.findAll();
        } else if (category != null && !category.isBlank()) {
            materials = materialRepository.findByActiveTrueAndCategoryIgnoreCaseOrderByNameAsc(category.trim());
        } else {
            materials = materialRepository.findByActiveTrueOrderByNameAsc();
        }

        if (category != null && !category.isBlank() && includeInactive) {
            String cat = category.trim().toLowerCase();
            materials = materials.stream()
                    .filter(m -> m.getCategory() != null && m.getCategory().toLowerCase().equals(cat))
                    .toList();
        }

        if (search != null && !search.isBlank()) {
            String q = search.trim().toLowerCase();
            materials = materials.stream()
                    .filter(m -> containsIgnoreCase(m.getName(), q)
                            || containsIgnoreCase(m.getDescription(), q)
                            || containsIgnoreCase(m.getBrand(), q)
                            || containsIgnoreCase(m.getCategory(), q))
                    .toList();
        }

        return materials.stream().map(this::toDto).toList();
    }

    public RentalMaterialResponseDto getMaterialById(Long id) {
        return toDto(findMaterialOrThrow(id));
    }

    @Transactional
    public RentalMaterialResponseDto createMaterial(RentalMaterialRequestDto request) {
        String name = request.getName().trim();
        if (materialRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Rental material with name '" + name + "' already exists");
        }
        validatePrices(request);

        RentalMaterial material = RentalMaterial.builder()
                .name(name)
                .description(request.getDescription())
                .brand(request.getBrand())
                .category(request.getCategory().trim())
                .imageUrl(request.getImageUrl())
                .dailyPrice(request.getDailyPrice())
                .weeklyPrice(request.getWeeklyPrice())
                .monthlyPrice(request.getMonthlyPrice())
                .depositAmount(request.getDepositAmount())
                .totalQuantity(request.getTotalQuantity())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        return toDto(materialRepository.save(material));
    }

    @Transactional
    public RentalMaterialResponseDto updateMaterial(Long id, RentalMaterialRequestDto request) {
        RentalMaterial material = findMaterialOrThrow(id);
        String name = request.getName().trim();
        if (materialRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Rental material with name '" + name + "' already exists");
        }
        validatePrices(request);

        material.setName(name);
        material.setDescription(request.getDescription());
        material.setBrand(request.getBrand());
        material.setCategory(request.getCategory().trim());
        material.setImageUrl(request.getImageUrl());
        material.setDailyPrice(request.getDailyPrice());
        material.setWeeklyPrice(request.getWeeklyPrice());
        material.setMonthlyPrice(request.getMonthlyPrice());
        material.setDepositAmount(request.getDepositAmount());
        material.setTotalQuantity(request.getTotalQuantity());
        if (request.getActive() != null) {
            material.setActive(request.getActive());
        }

        return toDto(materialRepository.save(material));
    }

    @Transactional
    public void deactivateMaterial(Long id) {
        RentalMaterial material = findMaterialOrThrow(id);
        material.setActive(false);
        materialRepository.save(material);
    }

    public List<MaterialUnitResponseDto> listUnits(Long materialId) {
        findMaterialOrThrow(materialId);
        return unitRepository.findByMaterialIdOrderBySerialNumberAsc(materialId).stream()
                .map(this::toUnitDto)
                .toList();
    }

    @Transactional
    public MaterialUnitResponseDto createUnit(Long materialId, MaterialUnitRequestDto request) {
        RentalMaterial material = findMaterialOrThrow(materialId);
        String serial = request.getSerialNumber().trim();
        if (unitRepository.existsBySerialNumberIgnoreCase(serial)) {
            throw new DuplicateResourceException("Material unit with serial number '" + serial + "' already exists");
        }

        RentalMaterialUnit unit = RentalMaterialUnit.builder()
                .material(material)
                .serialNumber(serial)
                .conditionNote(request.getConditionNote())
                .status(request.getStatus() != null ? request.getStatus() : MaterialUnitStatus.AVAILABLE)
                .build();

        return toUnitDto(unitRepository.save(unit));
    }

    @Transactional
    public MaterialUnitResponseDto updateUnit(Long unitId, MaterialUnitRequestDto request) {
        RentalMaterialUnit unit = unitRepository.findById(unitId)
                .orElseThrow(() -> new ResourceNotFoundException("Material unit not found with id: " + unitId));

        if (request.getSerialNumber() != null && !request.getSerialNumber().isBlank()) {
            String serial = request.getSerialNumber().trim();
            if (!serial.equalsIgnoreCase(unit.getSerialNumber())
                    && unitRepository.existsBySerialNumberIgnoreCase(serial)) {
                throw new DuplicateResourceException("Material unit with serial number '" + serial + "' already exists");
            }
            unit.setSerialNumber(serial);
        }
        if (request.getConditionNote() != null) {
            unit.setConditionNote(request.getConditionNote());
        }
        if (request.getStatus() != null) {
            unit.setStatus(request.getStatus());
        }

        return toUnitDto(unitRepository.save(unit));
    }

    public RentalMaterial findMaterialOrThrow(Long id) {
        return materialRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rental material not found with id: " + id));
    }

    private void validatePrices(RentalMaterialRequestDto request) {
        if (request.getDailyPrice() == null || request.getDailyPrice().signum() <= 0) {
            throw new IllegalArgumentException("Daily price must be greater than zero");
        }
        if (request.getDepositAmount() == null || request.getDepositAmount().signum() < 0) {
            throw new IllegalArgumentException("Deposit amount cannot be negative");
        }
        if (request.getWeeklyPrice() != null && request.getWeeklyPrice().signum() <= 0) {
            throw new IllegalArgumentException("Weekly price must be greater than zero");
        }
        if (request.getMonthlyPrice() != null && request.getMonthlyPrice().signum() <= 0) {
            throw new IllegalArgumentException("Monthly price must be greater than zero");
        }
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    private RentalMaterialResponseDto toDto(RentalMaterial m) {
        return RentalMaterialResponseDto.builder()
                .id(m.getId())
                .name(m.getName())
                .description(m.getDescription())
                .brand(m.getBrand())
                .category(m.getCategory())
                .imageUrl(m.getImageUrl())
                .dailyPrice(m.getDailyPrice())
                .weeklyPrice(m.getWeeklyPrice())
                .monthlyPrice(m.getMonthlyPrice())
                .depositAmount(m.getDepositAmount())
                .totalQuantity(m.getTotalQuantity())
                .active(m.getActive())
                .createdAt(m.getCreatedAt())
                .updatedAt(m.getUpdatedAt())
                .build();
    }

    private MaterialUnitResponseDto toUnitDto(RentalMaterialUnit u) {
        return MaterialUnitResponseDto.builder()
                .id(u.getId())
                .materialId(u.getMaterial().getId())
                .serialNumber(u.getSerialNumber())
                .conditionNote(u.getConditionNote())
                .status(u.getStatus())
                .createdAt(u.getCreatedAt())
                .updatedAt(u.getUpdatedAt())
                .build();
    }
}
