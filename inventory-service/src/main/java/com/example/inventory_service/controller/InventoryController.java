package com.example.inventory_service.controller;

import com.example.inventory_service.dto.InventoryRequestDto;
import com.example.inventory_service.dto.InventoryResponseDto;
import com.example.inventory_service.dto.StockAdjustmentDto;
import com.example.inventory_service.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * REST controller for inventory management, stock checks, and stock adjustments.
 */
@RestController
@RequestMapping("/api/inventories")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping
    public ResponseEntity<InventoryResponseDto> createInventory(@Valid @RequestBody InventoryRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.createInventory(requestDto));
    }

    @GetMapping
    public ResponseEntity<List<InventoryResponseDto>> getAllInventories() {
        return ResponseEntity.ok(inventoryService.getAllInventories());
    }

    @GetMapping("/low-stock")
    public ResponseEntity<List<InventoryResponseDto>> getLowStockInventories() {
        return ResponseEntity.ok(inventoryService.getLowStockInventories());
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventoryResponseDto> getInventoryById(@PathVariable Long id) {
        return ResponseEntity.ok(inventoryService.getInventoryById(id));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<InventoryResponseDto> getInventoryByProductId(@PathVariable Long productId) {
        return ResponseEntity.ok(inventoryService.getInventoryByProductId(productId));
    }

    @GetMapping("/sku/{sku}")
    public ResponseEntity<InventoryResponseDto> getInventoryBySku(@PathVariable String sku) {
        return ResponseEntity.ok(inventoryService.getInventoryBySku(sku));
    }

    @GetMapping("/product/{productId}/in-stock")
    public ResponseEntity<Map<String, Object>> isInStock(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") int quantity) {
        boolean inStock = inventoryService.isInStock(productId, quantity);
        return ResponseEntity.ok(Map.of(
                "productId", productId,
                "requestedQuantity", quantity,
                "inStock", inStock
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InventoryResponseDto> updateInventory(
            @PathVariable Long id,
            @Valid @RequestBody InventoryRequestDto requestDto) {
        return ResponseEntity.ok(inventoryService.updateInventory(id, requestDto));
    }

    @PatchMapping("/product/{productId}/deduct")
    public ResponseEntity<InventoryResponseDto> deductStock(
            @PathVariable Long productId,
            @Valid @RequestBody StockAdjustmentDto adjustmentDto) {
        return ResponseEntity.ok(inventoryService.deductStock(productId, adjustmentDto.getQuantity()));
    }

    @PatchMapping("/product/{productId}/restock")
    public ResponseEntity<InventoryResponseDto> restock(
            @PathVariable Long productId,
            @Valid @RequestBody StockAdjustmentDto adjustmentDto) {
        return ResponseEntity.ok(inventoryService.restock(productId, adjustmentDto.getQuantity()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInventory(@PathVariable Long id) {
        inventoryService.deleteInventory(id);
        return ResponseEntity.noContent().build();
    }
}
