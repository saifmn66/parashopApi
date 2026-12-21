package com.example.customer_service.service;

import com.example.customer_service.dto.BasketItemRequestDto;
import com.example.customer_service.dto.BasketResponseDto;

public interface BasketService {

    BasketResponseDto getBasketByUserId(Long userId);

    BasketResponseDto addItem(Long userId, BasketItemRequestDto requestDto);

    BasketResponseDto updateItemQuantity(Long userId, Long itemId, int quantity);

    BasketResponseDto removeItem(Long userId, Long itemId);

    void clearBasket(Long userId);
}
