package com.example.product_service.service;

import com.example.product_service.dto.DashboardSummaryDto;
import com.example.product_service.dto.DashboardSummaryDto.CategoryBreakdownDto;
import com.example.product_service.repository.CategoryRepository;
import com.example.product_service.repository.ProductRepository;
import com.example.product_service.repository.SubcategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final CategoryRepository categoryRepository;
    private final SubcategoryRepository subcategoryRepository;
    private final ProductRepository productRepository;

    @Override
    public DashboardSummaryDto getDashboardSummary() {
        long totalCategories = categoryRepository.count();
        long activeCategories = categoryRepository.countByActiveTrue();
        long totalSubcategories = subcategoryRepository.count();
        long activeSubcategories = subcategoryRepository.countByActiveTrue();
        long totalProducts = productRepository.count();
        long activeProducts = productRepository.countByActiveTrue();
        long inactiveProducts = productRepository.countByActiveFalse();

        BigDecimal avgPrice = productRepository.findAveragePrice();
        if (avgPrice != null) {
            avgPrice = avgPrice.setScale(2, RoundingMode.HALF_UP);
        } else {
            avgPrice = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        List<CategoryBreakdownDto> breakdown = categoryRepository.findAll().stream()
                .map(category -> CategoryBreakdownDto.builder()
                        .categoryId(category.getId())
                        .categoryName(category.getName())
                        .active(category.getActive())
                        .subcategoryCount(subcategoryRepository.countByCategoryId(category.getId()))
                        .productCount(productRepository.countByCategoryEntityId(category.getId()))
                        .build())
                .toList();

        return DashboardSummaryDto.builder()
                .totalCategories(totalCategories)
                .activeCategories(activeCategories)
                .totalSubcategories(totalSubcategories)
                .activeSubcategories(activeSubcategories)
                .totalProducts(totalProducts)
                .activeProducts(activeProducts)
                .inactiveProducts(inactiveProducts)
                .averageProductPrice(avgPrice)
                .categoryBreakdown(breakdown)
                .recentProducts(productRepository.findTop5ByOrderByCreatedAtDesc().stream()
                        .map(ProductServiceImpl::toResponseDtoStatic)
                        .toList())
                .build();
    }
}
