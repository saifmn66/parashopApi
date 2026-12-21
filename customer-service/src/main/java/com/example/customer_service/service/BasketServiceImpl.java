package com.example.customer_service.service;

import com.example.customer_service.dto.BasketItemRequestDto;
import com.example.customer_service.dto.BasketItemResponseDto;
import com.example.customer_service.dto.BasketResponseDto;
import com.example.customer_service.entity.Basket;
import com.example.customer_service.entity.BasketItem;
import com.example.customer_service.entity.User;
import com.example.customer_service.exception.ResourceNotFoundException;
import com.example.customer_service.repository.BasketItemRepository;
import com.example.customer_service.repository.BasketRepository;
import com.example.customer_service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BasketServiceImpl implements BasketService {

    private final BasketRepository basketRepository;
    private final BasketItemRepository basketItemRepository;
    private final UserRepository userRepository;

    @Override
    public BasketResponseDto getBasketByUserId(Long userId) {
        return toResponseDto(getOrCreateBasket(userId));
    }

    @Override
    public BasketResponseDto addItem(Long userId, BasketItemRequestDto requestDto) {
        Basket basket = getOrCreateBasket(userId);
        BasketItem existing = basketItemRepository
                .findByBasketIdAndProductId(basket.getId(), requestDto.getProductId())
                .orElse(null);

        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + requestDto.getQuantity());
            existing.setProductName(requestDto.getProductName());
            existing.setUnitPrice(requestDto.getUnitPrice());
            basketItemRepository.save(existing);
        } else {
            BasketItem newItem = BasketItem.builder()
                    .basket(basket)
                    .productId(requestDto.getProductId())
                    .productName(requestDto.getProductName())
                    .unitPrice(requestDto.getUnitPrice())
                    .quantity(requestDto.getQuantity())
                    .build();
            basket.getItems().add(newItem);
            basketRepository.save(basket);
        }

        return toResponseDto(basketRepository.findById(basket.getId()).orElseThrow());
    }

    @Override
    public BasketResponseDto updateItemQuantity(Long userId, Long itemId, int quantity) {
        Basket basket = getOrCreateBasket(userId);
        BasketItem item = basketItemRepository.findByIdAndBasketId(itemId, basket.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Basket item not found with id: " + itemId + " for user: " + userId));
        item.setQuantity(quantity);
        basketItemRepository.save(item);
        return toResponseDto(basketRepository.findById(basket.getId()).orElseThrow());
    }

    @Override
    public BasketResponseDto removeItem(Long userId, Long itemId) {
        Basket basket = getOrCreateBasket(userId);
        BasketItem item = basketItemRepository.findByIdAndBasketId(itemId, basket.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Basket item not found with id: " + itemId + " for user: " + userId));
        basket.getItems().remove(item);
        basketRepository.save(basket);
        return toResponseDto(basketRepository.findById(basket.getId()).orElseThrow());
    }

    @Override
    public void clearBasket(Long userId) {
        Basket basket = getOrCreateBasket(userId);
        basket.getItems().clear();
        basketRepository.save(basket);
    }

    private Basket getOrCreateBasket(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        return basketRepository.findByUserId(userId)
                .orElseGet(() -> basketRepository.save(Basket.builder().user(user).build()));
    }

    private BasketResponseDto toResponseDto(Basket basket) {
        List<BasketItemResponseDto> itemDtos = basket.getItems().stream()
                .map(item -> {
                    BigDecimal subtotal = item.getUnitPrice()
                            .multiply(BigDecimal.valueOf(item.getQuantity()))
                            .setScale(2, RoundingMode.HALF_UP);
                    return BasketItemResponseDto.builder()
                            .id(item.getId())
                            .productId(item.getProductId())
                            .productName(item.getProductName())
                            .unitPrice(item.getUnitPrice())
                            .quantity(item.getQuantity())
                            .subtotal(subtotal)
                            .build();
                })
                .toList();

        int totalItems = itemDtos.stream().mapToInt(BasketItemResponseDto::getQuantity).sum();
        BigDecimal totalAmount = itemDtos.stream()
                .map(BasketItemResponseDto::getSubtotal)
                .reduce(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), BigDecimal::add);

        return BasketResponseDto.builder()
                .id(basket.getId())
                .userId(basket.getUser().getId())
                .totalItems(totalItems)
                .totalAmount(totalAmount)
                .items(itemDtos)
                .updatedAt(basket.getUpdatedAt())
                .build();
    }
}
