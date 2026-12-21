package com.example.inventory_service.service;

import com.example.inventory_service.dto.InventoryRequestDto;
import com.example.inventory_service.dto.InventoryResponseDto;

import java.util.List;

public interface InventoryService {

    InventoryResponseDto createInventory(InventoryRequestDto requestDto);

    InventoryResponseDto getInventoryById(Long id);

    InventoryResponseDto getInventoryByProductId(Long productId);

    InventoryResponseDto getInventoryBySku(String sku);

    List<InventoryResponseDto> getAllInventories();

    List<InventoryResponseDto> getLowStockInventories();

    boolean isInStock(Long productId, int requiredQuantity);

    InventoryResponseDto updateInventory(Long id, InventoryRequestDto requestDto);

    InventoryResponseDto deductStock(Long productId, int quantity);

    InventoryResponseDto restock(Long productId, int quantity);

    void deleteInventory(Long id);
}
