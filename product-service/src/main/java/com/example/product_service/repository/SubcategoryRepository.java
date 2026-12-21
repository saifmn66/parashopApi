package com.example.product_service.repository;

import com.example.product_service.entity.Subcategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubcategoryRepository extends JpaRepository<Subcategory, Long> {

    List<Subcategory> findByCategoryId(Long categoryId);

    List<Subcategory> findByCategoryIdAndActiveTrue(Long categoryId);

    Optional<Subcategory> findBySlugIgnoreCase(String slug);

    boolean existsByCategoryIdAndNameIgnoreCase(Long categoryId, String name);

    boolean existsBySlugIgnoreCase(String slug);

    List<Subcategory> findByActiveTrue();

    List<Subcategory> findByActiveFalse();

    long countByActiveTrue();

    long countByCategoryId(Long categoryId);
}
