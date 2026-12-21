package com.example.inventory_service.service;

import com.example.inventory_service.client.ProductClient;
import com.example.inventory_service.dto.InventoryRequestDto;
import com.example.inventory_service.dto.InventoryResponseDto;
import com.example.inventory_service.entity.Inventory;
import com.example.inventory_service.exception.DuplicateResourceException;
import com.example.inventory_service.exception.InsufficientStockException;
import com.example.inventory_service.exception.ResourceNotFoundException;
import com.example.inventory_service.messaging.LowStockEventPublisher;
import com.example.inventory_service.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductClient productClient;
    private final LowStockEventPublisher lowStockEventPublisher;

    @Override
    public InventoryResponseDto createInventory(InventoryRequestDto requestDto) {
        productClient.validateProductExists(requestDto.getProductId(), requestDto.getSku());

        if (inventoryRepository.existsByProductId(requestDto.getProductId())) {
            throw new DuplicateResourceException("Inventory already exists for productId: " + requestDto.getProductId());
        }
        if (inventoryRepository.existsBySku(requestDto.getSku())) {
            throw new DuplicateResourceException("Inventory already exists for SKU: " + requestDto.getSku());
        }

        Inventory inventory = Inventory.builder()
                .productId(requestDto.getProductId())
                .sku(requestDto.getSku())
                .quantity(requestDto.getQuantity())
                .lowStockThreshold(requestDto.getLowStockThreshold() != null ? requestDto.getLowStockThreshold() : 10)
                .build();

        Inventory saved = inventoryRepository.save(inventory);
        lowStockEventPublisher.publishIfLowStock(saved);
        return toResponseDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryResponseDto getInventoryById(Long id) {
        return toResponseDto(findInventoryOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryResponseDto getInventoryByProductId(Long productId) {
        return toResponseDto(findByProductIdOrThrow(productId));
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryResponseDto getInventoryBySku(String sku) {
        Inventory inventory = inventoryRepository.findBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for SKU: " + sku));
        return toResponseDto(inventory);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryResponseDto> getAllInventories() {
        return inventoryRepository.findAll().stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryResponseDto> getLowStockInventories() {
        return inventoryRepository.findLowStockItems().stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isInStock(Long productId, int requiredQuantity) {
        if (requiredQuantity <= 0) {
            return true;
        }
        Inventory inventory = findByProductIdOrThrow(productId);
        return inventory.getQuantity() >= requiredQuantity;
    }

    @Override
    public InventoryResponseDto updateInventory(Long id, InventoryRequestDto requestDto) {
        Inventory existing = findInventoryOrThrow(id);
        productClient.validateProductExists(requestDto.getProductId(), requestDto.getSku());

        if (!existing.getProductId().equals(requestDto.getProductId())
                && inventoryRepository.existsByProductId(requestDto.getProductId())) {
            throw new DuplicateResourceException("Inventory already exists for productId: " + requestDto.getProductId());
        }
        if (!existing.getSku().equalsIgnoreCase(requestDto.getSku())
                && inventoryRepository.existsBySku(requestDto.getSku())) {
            throw new DuplicateResourceException("Inventory already exists for SKU: " + requestDto.getSku());
        }

        existing.setProductId(requestDto.getProductId());
        existing.setSku(requestDto.getSku());
        existing.setQuantity(requestDto.getQuantity());
        if (requestDto.getLowStockThreshold() != null) {
            existing.setLowStockThreshold(requestDto.getLowStockThreshold());
        }

        Inventory saved = inventoryRepository.save(existing);
        lowStockEventPublisher.publishIfLowStock(saved);
        return toResponseDto(saved);
    }

    @Override
    public InventoryResponseDto deductStock(Long productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Deduction quantity must be positive");
        }
        Inventory existing = findByProductIdOrThrow(productId);
        if (existing.getQuantity() < quantity) {
            throw new InsufficientStockException(
                    "Insufficient stock for productId " + productId + ": available=" + existing.getQuantity() + ", requested=" + quantity);
        }
        existing.setQuantity(existing.getQuantity() - quantity);
        Inventory saved = inventoryRepository.save(existing);
        lowStockEventPublisher.publishIfLowStock(saved);
        return toResponseDto(saved);
    }

    @Override
    public InventoryResponseDto restock(Long productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Restock quantity must be positive");
        }
        Inventory existing = findByProductIdOrThrow(productId);
        existing.setQuantity(existing.getQuantity() + quantity);
        return toResponseDto(inventoryRepository.save(existing));
    }

    @Override
    public void deleteInventory(Long id) {
        Inventory existing = findInventoryOrThrow(id);
        inventoryRepository.delete(existing);
    }

    private Inventory findInventoryOrThrow(Long id) {
        return inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found with id: " + id));
    }

    private Inventory findByProductIdOrThrow(Long productId) {
        return inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for productId: " + productId));
    }

    private InventoryResponseDto toResponseDto(Inventory inventory) {
        return InventoryResponseDto.builder()
                .id(inventory.getId())
                .productId(inventory.getProductId())
                .sku(inventory.getSku())
                .quantity(inventory.getQuantity())
                .lowStockThreshold(inventory.getLowStockThreshold())
                .lowStock(inventory.isLowStock())
                .createdAt(inventory.getCreatedAt())
                .updatedAt(inventory.getUpdatedAt())
                .build();
    }
}
