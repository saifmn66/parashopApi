package com.example.product_service.service;

import com.example.product_service.dto.ProductRequestDto;
import com.example.product_service.dto.ProductResponseDto;
import com.example.product_service.entity.Category;
import com.example.product_service.entity.Product;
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
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SubcategoryRepository subcategoryRepository;

    @Override
    public ProductResponseDto createProduct(ProductRequestDto requestDto) {
        if (productRepository.existsBySku(requestDto.getSku())) {
            throw new DuplicateResourceException("Product already exists with SKU: " + requestDto.getSku());
        }
        ResolvedTaxonomy taxonomy = resolveTaxonomy(requestDto);
        Product product = Product.builder()
                .sku(requestDto.getSku())
                .name(requestDto.getName())
                .brand(requestDto.getBrand())
                .category(taxonomy.categoryName())
                .categoryEntity(taxonomy.category())
                .subcategory(taxonomy.subcategory())
                .description(requestDto.getDescription())
                .imageUrl(requestDto.getImageUrl())
                .price(requestDto.getPrice())
                .active(requestDto.getActive() != null ? requestDto.getActive() : true)
                .build();
        return toResponseDto(productRepository.save(product));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponseDto getProductById(Long id) {
        return toResponseDto(findProductOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponseDto getProductBySku(String sku) {
        Product product = productRepository.findBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with SKU: " + sku));
        return toResponseDto(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponseDto> getAllProducts() {
        return productRepository.findAll().stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponseDto> getActiveProducts() {
        return productRepository.findByActiveTrue().stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponseDto> getProductsByActive(boolean active) {
        return (active ? productRepository.findByActiveTrue() : productRepository.findByActiveFalse()).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponseDto> getProductsByCategory(String category) {
        return productRepository.findByCategoryIgnoreCase(category).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponseDto> getProductsByCategoryId(Long categoryId) {
        return productRepository.findByCategoryEntityId(categoryId).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponseDto> getProductsBySubcategoryId(Long subcategoryId) {
        return productRepository.findBySubcategoryId(subcategoryId).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponseDto> searchProductsByName(String name) {
        return productRepository.findByNameContainingIgnoreCase(name).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    public ProductResponseDto updateProduct(Long id, ProductRequestDto requestDto) {
        Product existing = findProductOrThrow(id);
        if (!existing.getSku().equalsIgnoreCase(requestDto.getSku())
                && productRepository.existsBySku(requestDto.getSku())) {
            throw new DuplicateResourceException("Product already exists with SKU: " + requestDto.getSku());
        }
        ResolvedTaxonomy taxonomy = resolveTaxonomy(requestDto);
        existing.setSku(requestDto.getSku());
        existing.setName(requestDto.getName());
        existing.setBrand(requestDto.getBrand());
        existing.setCategory(taxonomy.categoryName());
        existing.setCategoryEntity(taxonomy.category());
        existing.setSubcategory(taxonomy.subcategory());
        existing.setDescription(requestDto.getDescription());
        existing.setImageUrl(requestDto.getImageUrl());
        existing.setPrice(requestDto.getPrice());
        if (requestDto.getActive() != null) {
            existing.setActive(requestDto.getActive());
        }
        return toResponseDto(productRepository.save(existing));
    }

    @Override
    public ProductResponseDto toggleProductActive(Long id) {
        Product existing = findProductOrThrow(id);
        existing.setActive(!Boolean.TRUE.equals(existing.getActive()));
        return toResponseDto(productRepository.save(existing));
    }

    @Override
    public void deleteProduct(Long id) {
        Product existing = findProductOrThrow(id);
        productRepository.delete(existing);
    }

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private ResolvedTaxonomy resolveTaxonomy(ProductRequestDto requestDto) {
        Category category = null;
        Subcategory subcategory = null;

        if (requestDto.getSubcategoryId() != null) {
            subcategory = subcategoryRepository.findById(requestDto.getSubcategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Subcategory not found with id: " + requestDto.getSubcategoryId()));
        }

        if (requestDto.getCategoryId() != null) {
            category = categoryRepository.findById(requestDto.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Category not found with id: " + requestDto.getCategoryId()));
        } else if (subcategory != null) {
            category = subcategory.getCategory();
        }

        if (category != null && subcategory != null
                && !subcategory.getCategory().getId().equals(category.getId())) {
            throw new IllegalArgumentException(
                    "Subcategory " + subcategory.getId() + " does not belong to category " + category.getId());
        }

        String categoryName = category != null ? category.getName() : requestDto.getCategory();
        if (categoryName == null || categoryName.isBlank()) {
            throw new IllegalArgumentException("Either category or categoryId is required");
        }
        return new ResolvedTaxonomy(categoryName.trim(), category, subcategory);
    }

    static ProductResponseDto toResponseDtoStatic(Product product) {
        return ProductResponseDto.builder()
                .id(product.getId())
                .sku(product.getSku())
                .name(product.getName())
                .brand(product.getBrand())
                .category(product.getCategory())
                .categoryId(product.getCategoryEntity() != null ? product.getCategoryEntity().getId() : null)
                .subcategoryId(product.getSubcategory() != null ? product.getSubcategory().getId() : null)
                .subcategoryName(product.getSubcategory() != null ? product.getSubcategory().getName() : null)
                .description(product.getDescription())
                .imageUrl(product.getImageUrl())
                .price(product.getPrice())
                .active(product.getActive())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }

    private ProductResponseDto toResponseDto(Product product) {
        return toResponseDtoStatic(product);
    }

    private record ResolvedTaxonomy(String categoryName, Category category, Subcategory subcategory) {
    }
}
