package com.example.product_service.service;

import com.example.product_service.dto.SubcategoryRequestDto;
import com.example.product_service.dto.SubcategoryResponseDto;
import com.example.product_service.entity.Category;
import com.example.product_service.entity.Subcategory;
import com.example.product_service.exception.DuplicateResourceException;
import com.example.product_service.exception.ResourceNotFoundException;
import com.example.product_service.repository.CategoryRepository;
import com.example.product_service.repository.ProductRepository;
import com.example.product_service.repository.SubcategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SubcategoryServiceImpl implements SubcategoryService {

    private final SubcategoryRepository subcategoryRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Override
    public SubcategoryResponseDto createSubcategory(SubcategoryRequestDto requestDto) {
        Category category = findCategoryOrThrow(requestDto.getCategoryId());
        String name = requestDto.getName().trim();
        String slug = resolveSlug(requestDto.getSlug(), category.getName() + "-" + name);

        if (subcategoryRepository.existsByCategoryIdAndNameIgnoreCase(category.getId(), name)) {
            throw new DuplicateResourceException(
                    "Subcategory '" + name + "' already exists in category '" + category.getName() + "'");
        }
        if (subcategoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new DuplicateResourceException("Subcategory already exists with slug: " + slug);
        }

        Subcategory subcategory = Subcategory.builder()
                .category(category)
                .name(name)
                .slug(slug)
                .description(requestDto.getDescription())
                .imageUrl(requestDto.getImageUrl())
                .active(requestDto.getActive() != null ? requestDto.getActive() : true)
                .build();
        return toResponseDto(subcategoryRepository.save(subcategory));
    }

    @Override
    @Transactional(readOnly = true)
    public SubcategoryResponseDto getSubcategoryById(Long id) {
        return toResponseDto(findSubcategoryOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public SubcategoryResponseDto getSubcategoryBySlug(String slug) {
        Subcategory subcategory = subcategoryRepository.findBySlugIgnoreCase(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found with slug: " + slug));
        return toResponseDto(subcategory);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubcategoryResponseDto> getAllSubcategories() {
        return subcategoryRepository.findAll().stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubcategoryResponseDto> getActiveSubcategories() {
        return subcategoryRepository.findByActiveTrue().stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubcategoryResponseDto> getSubcategoriesByActive(boolean active) {
        return (active ? subcategoryRepository.findByActiveTrue() : subcategoryRepository.findByActiveFalse()).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubcategoryResponseDto> getSubcategoriesByCategoryId(Long categoryId) {
        findCategoryOrThrow(categoryId);
        return subcategoryRepository.findByCategoryId(categoryId).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    public SubcategoryResponseDto updateSubcategory(Long id, SubcategoryRequestDto requestDto) {
        Subcategory existing = findSubcategoryOrThrow(id);
        Category category = findCategoryOrThrow(requestDto.getCategoryId());
        String name = requestDto.getName().trim();
        String slug = resolveSlug(requestDto.getSlug(), category.getName() + "-" + name);

        boolean nameOrCategoryChanged = !existing.getCategory().getId().equals(category.getId())
                || !existing.getName().equalsIgnoreCase(name);
        if (nameOrCategoryChanged
                && subcategoryRepository.existsByCategoryIdAndNameIgnoreCase(category.getId(), name)) {
            throw new DuplicateResourceException(
                    "Subcategory '" + name + "' already exists in category '" + category.getName() + "'");
        }
        if (!existing.getSlug().equalsIgnoreCase(slug) && subcategoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new DuplicateResourceException("Subcategory already exists with slug: " + slug);
        }

        existing.setCategory(category);
        existing.setName(name);
        existing.setSlug(slug);
        existing.setDescription(requestDto.getDescription());
        existing.setImageUrl(requestDto.getImageUrl());
        if (requestDto.getActive() != null) {
            existing.setActive(requestDto.getActive());
        }
        return toResponseDto(subcategoryRepository.save(existing));
    }

    @Override
    public SubcategoryResponseDto toggleSubcategoryActive(Long id) {
        Subcategory existing = findSubcategoryOrThrow(id);
        existing.setActive(!Boolean.TRUE.equals(existing.getActive()));
        return toResponseDto(subcategoryRepository.save(existing));
    }

    @Override
    public void deleteSubcategory(Long id) {
        Subcategory existing = findSubcategoryOrThrow(id);
        subcategoryRepository.delete(existing);
    }

    private Category findCategoryOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }

    private Subcategory findSubcategoryOrThrow(Long id) {
        return subcategoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found with id: " + id));
    }

    private String resolveSlug(String requestedSlug, String fallback) {
        String slug = SlugUtil.toSlug(requestedSlug, fallback);
        if (slug.isBlank()) {
            throw new IllegalArgumentException("Subcategory slug could not be generated");
        }
        return slug;
    }

    private SubcategoryResponseDto toResponseDto(Subcategory subcategory) {
        return SubcategoryResponseDto.builder()
                .id(subcategory.getId())
                .categoryId(subcategory.getCategory().getId())
                .categoryName(subcategory.getCategory().getName())
                .name(subcategory.getName())
                .slug(subcategory.getSlug())
                .description(subcategory.getDescription())
                .imageUrl(subcategory.getImageUrl())
                .active(subcategory.getActive())
                .productCount(productRepository.countBySubcategoryId(subcategory.getId()))
                .createdAt(subcategory.getCreatedAt())
                .updatedAt(subcategory.getUpdatedAt())
                .build();
    }
}
