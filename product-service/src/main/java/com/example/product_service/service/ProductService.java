package com.example.product_service.service;

import com.example.product_service.dto.ProductRequestDto;
import com.example.product_service.dto.ProductResponseDto;

import java.util.List;

public interface ProductService {

    ProductResponseDto createProduct(ProductRequestDto requestDto);

    ProductResponseDto getProductById(Long id);

    ProductResponseDto getProductBySku(String sku);

    List<ProductResponseDto> getAllProducts();

    List<ProductResponseDto> getActiveProducts();

    List<ProductResponseDto> getProductsByActive(boolean active);

    List<ProductResponseDto> getProductsByCategory(String category);

    List<ProductResponseDto> getProductsByCategoryId(Long categoryId);

    List<ProductResponseDto> getProductsBySubcategoryId(Long subcategoryId);

    List<ProductResponseDto> searchProductsByName(String name);

    ProductResponseDto updateProduct(Long id, ProductRequestDto requestDto);

    ProductResponseDto toggleProductActive(Long id);

    void deleteProduct(Long id);
}
