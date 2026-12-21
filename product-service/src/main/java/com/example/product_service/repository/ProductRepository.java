package com.example.product_service.repository;

import com.example.product_service.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySku(String sku);

    boolean existsBySku(String sku);

    List<Product> findByCategoryIgnoreCase(String category);

    List<Product> findByCategoryEntityId(Long categoryId);

    List<Product> findBySubcategoryId(Long subcategoryId);

    List<Product> findByNameContainingIgnoreCase(String name);

    List<Product> findByActiveTrue();

    List<Product> findByActiveFalse();

    long countByActiveTrue();

    long countByActiveFalse();

    long countByCategoryEntityId(Long categoryId);

    long countBySubcategoryId(Long subcategoryId);

    List<Product> findTop5ByOrderByCreatedAtDesc();

    @Query("SELECT AVG(p.price) FROM Product p")
    BigDecimal findAveragePrice();
}
