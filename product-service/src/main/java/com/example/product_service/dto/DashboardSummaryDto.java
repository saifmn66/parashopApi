package com.example.product_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardSummaryDto {
    private long totalCategories;
    private long activeCategories;
    private long totalSubcategories;
    private long activeSubcategories;
    private long totalProducts;
    private long activeProducts;
    private long inactiveProducts;
    private BigDecimal averageProductPrice;
    private List<CategoryBreakdownDto> categoryBreakdown;
    private List<ProductResponseDto> recentProducts;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CategoryBreakdownDto {
        private Long categoryId;
        private String categoryName;
        private Boolean active;
        private long subcategoryCount;
        private long productCount;
    }
}
