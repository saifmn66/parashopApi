package com.example.customer_service.repository;

import com.example.customer_service.entity.BasketItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BasketItemRepository extends JpaRepository<BasketItem, Long> {

    Optional<BasketItem> findByBasketIdAndProductId(Long basketId, Long productId);

    Optional<BasketItem> findByIdAndBasketId(Long id, Long basketId);
}
