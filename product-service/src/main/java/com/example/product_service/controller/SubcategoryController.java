package com.example.product_service.controller;

import com.example.product_service.dto.SubcategoryRequestDto;
import com.example.product_service.dto.SubcategoryResponseDto;
import com.example.product_service.service.SubcategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller exposing CRUD and lookup endpoints for ParaShop subcategories.
 */
@RestController
@RequestMapping("/api/subcategories")
@RequiredArgsConstructor
public class SubcategoryController {

    private final SubcategoryService subcategoryService;

    @PostMapping
    public ResponseEntity<SubcategoryResponseDto> createSubcategory(
            @Valid @RequestBody SubcategoryRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(subcategoryService.createSubcategory(requestDto));
    }

    @GetMapping
    public ResponseEntity<List<SubcategoryResponseDto>> getSubcategories(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Boolean activeOnly) {
        if (categoryId != null) {
            return ResponseEntity.ok(subcategoryService.getSubcategoriesByCategoryId(categoryId));
        }
        if (Boolean.TRUE.equals(activeOnly)) {
            return ResponseEntity.ok(subcategoryService.getActiveSubcategories());
        }
        return ResponseEntity.ok(subcategoryService.getAllSubcategories());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubcategoryResponseDto> getSubcategoryById(@PathVariable Long id) {
        return ResponseEntity.ok(subcategoryService.getSubcategoryById(id));
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<SubcategoryResponseDto> getSubcategoryBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(subcategoryService.getSubcategoryBySlug(slug));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SubcategoryResponseDto> updateSubcategory(
            @PathVariable Long id,
            @Valid @RequestBody SubcategoryRequestDto requestDto) {
        return ResponseEntity.ok(subcategoryService.updateSubcategory(id, requestDto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSubcategory(@PathVariable Long id) {
        subcategoryService.deleteSubcategory(id);
        return ResponseEntity.noContent().build();
    }
}
