package com.example.customer_service.controller;

import com.example.customer_service.dto.BasketItemRequestDto;
import com.example.customer_service.dto.BasketItemUpdateDto;
import com.example.customer_service.dto.BasketResponseDto;
import com.example.customer_service.service.BasketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for managing user shopping baskets.
 */
@RestController
@RequestMapping("/api/baskets")
@RequiredArgsConstructor
public class BasketController {

    private final BasketService basketService;

    @GetMapping("/user/{userId}")
    public ResponseEntity<BasketResponseDto> getBasketByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(basketService.getBasketByUserId(userId));
    }

    @PostMapping("/user/{userId}/items")
    public ResponseEntity<BasketResponseDto> addItem(
            @PathVariable Long userId,
            @Valid @RequestBody BasketItemRequestDto requestDto) {
        return ResponseEntity.ok(basketService.addItem(userId, requestDto));
    }

    @PutMapping("/user/{userId}/items/{itemId}")
    public ResponseEntity<BasketResponseDto> updateItemQuantity(
            @PathVariable Long userId,
            @PathVariable Long itemId,
            @Valid @RequestBody BasketItemUpdateDto updateDto) {
        return ResponseEntity.ok(basketService.updateItemQuantity(userId, itemId, updateDto.getQuantity()));
    }

    @DeleteMapping("/user/{userId}/items/{itemId}")
    public ResponseEntity<BasketResponseDto> removeItem(
            @PathVariable Long userId,
            @PathVariable Long itemId) {
        return ResponseEntity.ok(basketService.removeItem(userId, itemId));
    }

    @DeleteMapping("/user/{userId}")
    public ResponseEntity<Void> clearBasket(@PathVariable Long userId) {
        basketService.clearBasket(userId);      
        return ResponseEntity.noContent().build();
    }
}
