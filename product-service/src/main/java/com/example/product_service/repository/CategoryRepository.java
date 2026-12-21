package com.example.product_service.repository;

import com.example.product_service.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByNameIgnoreCase(String name);

    Optional<Category> findBySlugIgnoreCase(String slug);

    boolean existsByNameIgnoreCase(String name);

    boolean existsBySlugIgnoreCase(String slug);

    List<Category> findByActiveTrue();

    List<Category> findByActiveFalse();

    List<Category> findByNameContainingIgnoreCase(String name);

    long countByActiveTrue();
}
