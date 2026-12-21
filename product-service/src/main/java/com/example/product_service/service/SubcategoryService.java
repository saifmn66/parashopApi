package com.example.product_service.service;

import com.example.product_service.dto.SubcategoryRequestDto;
import com.example.product_service.dto.SubcategoryResponseDto;

import java.util.List;

public interface SubcategoryService {

    SubcategoryResponseDto createSubcategory(SubcategoryRequestDto requestDto);

    SubcategoryResponseDto getSubcategoryById(Long id);

    SubcategoryResponseDto getSubcategoryBySlug(String slug);

    List<SubcategoryResponseDto> getAllSubcategories();

    List<SubcategoryResponseDto> getActiveSubcategories();

    List<SubcategoryResponseDto> getSubcategoriesByActive(boolean active);

    List<SubcategoryResponseDto> getSubcategoriesByCategoryId(Long categoryId);

    SubcategoryResponseDto updateSubcategory(Long id, SubcategoryRequestDto requestDto);

    SubcategoryResponseDto toggleSubcategoryActive(Long id);

    void deleteSubcategory(Long id);
}
