package com.example.product_service.controller;

import com.example.product_service.dto.CategoryRequestDto;
import com.example.product_service.dto.CategoryResponseDto;
import com.example.product_service.dto.DashboardSummaryDto;
import com.example.product_service.dto.ProductRequestDto;
import com.example.product_service.dto.ProductResponseDto;
import com.example.product_service.dto.SubcategoryRequestDto;
import com.example.product_service.dto.SubcategoryResponseDto;
import com.example.product_service.service.AdminDashboardService;
import com.example.product_service.service.CategoryService;
import com.example.product_service.service.ProductService;
import com.example.product_service.service.SubcategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin REST controller for managing the ParaShop dashboard, products, categories, and subcategories.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminDashboardService dashboardService;
    private final ProductService productService;
    private final CategoryService categoryService;
    private final SubcategoryService subcategoryService;

    // --- Dashboard ---

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardSummaryDto> getDashboardSummary() {
        return ResponseEntity.ok(dashboardService.getDashboardSummary());
    }

    // --- Products CRUD & management ---

    @PostMapping("/products")
    public ResponseEntity<ProductResponseDto> createProduct(@Valid @RequestBody ProductRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(requestDto));
    }

    @GetMapping("/products")
    public ResponseEntity<List<ProductResponseDto>> getProducts(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long subcategoryId,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Boolean active) {
        if (subcategoryId != null) {
            return ResponseEntity.ok(productService.getProductsBySubcategoryId(subcategoryId));
        }
        if (categoryId != null) {
            return ResponseEntity.ok(productService.getProductsByCategoryId(categoryId));
        }
        if (name != null && !name.isBlank()) {
            return ResponseEntity.ok(productService.searchProductsByName(name));
        }
        if (active != null) {
            return ResponseEntity.ok(productService.getProductsByActive(active));
        }
        return ResponseEntity.ok(productService.getAllProducts());
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<ProductResponseDto> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @PutMapping("/products/{id}")
    public ResponseEntity<ProductResponseDto> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequestDto requestDto) {
        return ResponseEntity.ok(productService.updateProduct(id, requestDto));
    }

    @PatchMapping("/products/{id}/toggle-active")
    public ResponseEntity<ProductResponseDto> toggleProductActive(@PathVariable Long id) {
        return ResponseEntity.ok(productService.toggleProductActive(id));
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    // --- Categories CRUD & management ---

    @PostMapping("/categories")
    public ResponseEntity<CategoryResponseDto> createCategory(@Valid @RequestBody CategoryRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.createCategory(requestDto));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryResponseDto>> getCategories(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Boolean active) {
        if (name != null && !name.isBlank()) {
            return ResponseEntity.ok(categoryService.searchCategoriesByName(name));
        }
        if (active != null) {
            return ResponseEntity.ok(categoryService.getCategoriesByActive(active));
        }
        return ResponseEntity.ok(categoryService.getAllCategories());
    }

    @GetMapping("/categories/{id}")
    public ResponseEntity<CategoryResponseDto> getCategoryById(@PathVariable Long id) {
        return ResponseEntity.ok(categoryService.getCategoryById(id));
    }

    @PutMapping("/categories/{id}")
    public ResponseEntity<CategoryResponseDto> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequestDto requestDto) {
        return ResponseEntity.ok(categoryService.updateCategory(id, requestDto));
    }

    @PatchMapping("/categories/{id}/toggle-active")
    public ResponseEntity<CategoryResponseDto> toggleCategoryActive(@PathVariable Long id) {
        return ResponseEntity.ok(categoryService.toggleCategoryActive(id));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    // --- Subcategories CRUD & management ---

    @PostMapping("/subcategories")
    public ResponseEntity<SubcategoryResponseDto> createSubcategory(
            @Valid @RequestBody SubcategoryRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(subcategoryService.createSubcategory(requestDto));
    }

    @GetMapping("/subcategories")
    public ResponseEntity<List<SubcategoryResponseDto>> getSubcategories(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Boolean active) {
        if (categoryId != null) {
            return ResponseEntity.ok(subcategoryService.getSubcategoriesByCategoryId(categoryId));
        }
        if (active != null) {
            return ResponseEntity.ok(subcategoryService.getSubcategoriesByActive(active));
        }
        return ResponseEntity.ok(subcategoryService.getAllSubcategories());
    }

    @GetMapping("/subcategories/{id}")
    public ResponseEntity<SubcategoryResponseDto> getSubcategoryById(@PathVariable Long id) {
        return ResponseEntity.ok(subcategoryService.getSubcategoryById(id));
    }

    @PutMapping("/subcategories/{id}")
    public ResponseEntity<SubcategoryResponseDto> updateSubcategory(
            @PathVariable Long id,
            @Valid @RequestBody SubcategoryRequestDto requestDto) {
        return ResponseEntity.ok(subcategoryService.updateSubcategory(id, requestDto));
    }

    @PatchMapping("/subcategories/{id}/toggle-active")
    public ResponseEntity<SubcategoryResponseDto> toggleSubcategoryActive(@PathVariable Long id) {
        return ResponseEntity.ok(subcategoryService.toggleSubcategoryActive(id));
    }

    @DeleteMapping("/subcategories/{id}")
    public ResponseEntity<Void> deleteSubcategory(@PathVariable Long id) {
        subcategoryService.deleteSubcategory(id);
        return ResponseEntity.noContent().build();
    }
}
