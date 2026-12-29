package com.example.product_service.service;

import com.example.product_service.dto.CategoryRequestDto;
import com.example.product_service.dto.CategoryResponseDto;
import com.example.product_service.entity.Category;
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
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final SubcategoryRepository subcategoryRepository;
    private final ProductRepository productRepository;

    @Override
    public CategoryResponseDto createCategory(CategoryRequestDto requestDto) {
        String name = requestDto.getName().trim();
        String slug = resolveSlug(requestDto.getSlug(), name);

        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category already exists with name: " + name);
        }
        if (categoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new DuplicateResourceException("Category already exists with slug: " + slug);
        }

        Category category = Category.builder()
                .name(name)
                .slug(slug)
                .description(requestDto.getDescription())
                .imageUrl(requestDto.getImageUrl())
                .active(requestDto.getActive() != null ? requestDto.getActive() : true)
                .build();
        return toResponseDto(categoryRepository.save(category));
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponseDto getCategoryById(Long id) {
        return toResponseDto(findCategoryOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponseDto getCategoryBySlug(String slug) {
        Category category = categoryRepository.findBySlugIgnoreCase(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with slug: " + slug));
        return toResponseDto(category);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponseDto> getAllCategories() {
        return categoryRepository.findAll().stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponseDto> getActiveCategories() {
        return categoryRepository.findByActiveTrue().stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponseDto> getCategoriesByActive(boolean active) {
        return (active ? categoryRepository.findByActiveTrue() : categoryRepository.findByActiveFalse()).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponseDto> searchCategoriesByName(String name) {
        return categoryRepository.findByNameContainingIgnoreCase(name).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    public CategoryResponseDto updateCategory(Long id, CategoryRequestDto requestDto) {
        Category existing = findCategoryOrThrow(id);
        String name = requestDto.getName().trim();
        String slug = resolveSlug(requestDto.getSlug(), name);

        if (!existing.getName().equalsIgnoreCase(name) && categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category already exists with name: " + name);
        }
        if (!existing.getSlug().equalsIgnoreCase(slug) && categoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new DuplicateResourceException("Category already exists with slug: " + slug);
        }

        existing.setName(name);
        existing.setSlug(slug);
        existing.setDescription(requestDto.getDescription());
        existing.setImageUrl(requestDto.getImageUrl());
        if (requestDto.getActive() != null) {
            existing.setActive(requestDto.getActive());
        }
        return toResponseDto(categoryRepository.save(existing));
    }

    @Override
    public CategoryResponseDto toggleCategoryActive(Long id) {
        Category existing = findCategoryOrThrow(id);
        existing.setActive(!Boolean.TRUE.equals(existing.getActive()));
        return toResponseDto(categoryRepository.save(existing));
    }

    @Override
    public void deleteCategory(Long id) {
        Category existing = findCategoryOrThrow(id);
        categoryRepository.delete(existing);
    }

    private Category findCategoryOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }

    private String resolveSlug(String requestedSlug, String name) {
        String slug = SlugUtil.toSlug(requestedSlug, name);
        if (slug.isBlank()) {
            throw new IllegalArgumentException("Category slug could not be generated from name");
        }
        return slug;
    }

    private CategoryResponseDto toResponseDto(Category category) {
        return CategoryResponseDto.builder()
                .id(category.getId())
                .name(category.getName())
                .slug(category.getSlug())
                .description(category.getDescription())
                .imageUrl(category.getImageUrl())
                .active(category.getActive())
                .subcategoryCount(subcategoryRepository.countByCategoryId(category.getId()))
                .productCount(productRepository.countByCategoryEntityId(category.getId()))
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }
}
