package com.example.product_service.service;

import com.example.product_service.dto.CategoryRequestDto;
import com.example.product_service.dto.CategoryResponseDto;

import java.util.List;

public interface CategoryService {

    CategoryResponseDto createCategory(CategoryRequestDto requestDto);

    CategoryResponseDto getCategoryById(Long id);

    CategoryResponseDto getCategoryBySlug(String slug);

    List<CategoryResponseDto> getAllCategories();

    List<CategoryResponseDto> getActiveCategories();

    List<CategoryResponseDto> getCategoriesByActive(boolean active);

    List<CategoryResponseDto> searchCategoriesByName(String name);

    CategoryResponseDto updateCategory(Long id, CategoryRequestDto requestDto);

    CategoryResponseDto toggleCategoryActive(Long id);

    void deleteCategory(Long id);
}
