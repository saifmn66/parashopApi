package com.example.product_service;

import com.example.product_service.dto.CategoryRequestDto;
import com.example.product_service.dto.ProductRequestDto;
import com.example.product_service.dto.SubcategoryRequestDto;
import com.example.product_service.repository.CategoryRepository;
import com.example.product_service.repository.ProductRepository;
import com.example.product_service.repository.SubcategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminAndCategoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SubcategoryRepository subcategoryRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        subcategoryRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    void shouldManageCategoriesSubcategoriesProductsAndDashboardViaAdminUrls() throws Exception {
        // 1. Create Category via /api/admin/categories
        CategoryRequestDto categoryRequest = CategoryRequestDto.builder()
                .name("Skincare")
                .description("Facial and body skincare products")
                .active(true)
                .build();

        String categoryJson = mockMvc.perform(post("/api/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(categoryRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Skincare"))
                .andExpect(jsonPath("$.slug").value("skincare"))
                .andReturn().getResponse().getContentAsString();
        Long categoryId = objectMapper.readTree(categoryJson).get("id").asLong();

        // Duplicate category -> 409 Conflict
        mockMvc.perform(post("/api/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(categoryRequest)))
                .andExpect(status().isConflict());

        // 2. Create Subcategory via /api/admin/subcategories
        SubcategoryRequestDto subRequest = SubcategoryRequestDto.builder()
                .categoryId(categoryId)
                .name("Serums")
                .description("Concentrated treatment serums")
                .build();

        String subJson = mockMvc.perform(post("/api/admin/subcategories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(subRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Serums"))
                .andExpect(jsonPath("$.slug").value("skincare-serums"))
                .andExpect(jsonPath("$.categoryId").value(categoryId))
                .andReturn().getResponse().getContentAsString();
        Long subcategoryId = objectMapper.readTree(subJson).get("id").asLong();

        // Verify public nested lookup
        mockMvc.perform(get("/api/categories/{id}/subcategories", categoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 3. Create Product via /api/admin/products using categoryId & subcategoryId
        ProductRequestDto productRequest = ProductRequestDto.builder()
                .sku("PARA-SER-001")
                .name("Hyaluronic Serum")
                .brand("CeraVe")
                .categoryId(categoryId)
                .subcategoryId(subcategoryId)
                .price(new BigDecimal("200.00"))
                .active(true)
                .build();

        String prodJson = mockMvc.perform(post("/api/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(productRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("Skincare"))
                .andExpect(jsonPath("$.categoryId").value(categoryId))
                .andExpect(jsonPath("$.subcategoryId").value(subcategoryId))
                .andExpect(jsonPath("$.subcategoryName").value("Serums"))
                .andReturn().getResponse().getContentAsString();
        Long productId = objectMapper.readTree(prodJson).get("id").asLong();

        // 4. Dashboard summary
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCategories").value(1))
                .andExpect(jsonPath("$.activeCategories").value(1))
                .andExpect(jsonPath("$.totalSubcategories").value(1))
                .andExpect(jsonPath("$.totalProducts").value(1))
                .andExpect(jsonPath("$.activeProducts").value(1))
                .andExpect(jsonPath("$.inactiveProducts").value(0))
                .andExpect(jsonPath("$.averageProductPrice").value(200.00))
                .andExpect(jsonPath("$.categoryBreakdown", hasSize(1)))
                .andExpect(jsonPath("$.categoryBreakdown[0].subcategoryCount").value(1))
                .andExpect(jsonPath("$.categoryBreakdown[0].productCount").value(1))
                .andExpect(jsonPath("$.recentProducts", hasSize(1)));

        // 5. Toggle active status on product
        mockMvc.perform(patch("/api/admin/products/{id}/toggle-active", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/api/admin/products").param("active", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 6. Update subcategory
        SubcategoryRequestDto updateSub = SubcategoryRequestDto.builder()
                .categoryId(categoryId)
                .name("Face Serums")
                .slug("face-serums")
                .active(true)
                .build();

        mockMvc.perform(put("/api/admin/subcategories/{id}", subcategoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateSub)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Face Serums"))
                .andExpect(jsonPath("$.slug").value("face-serums"));

        // 7. Toggle active on category & subcategory
        mockMvc.perform(patch("/api/admin/categories/{id}/toggle-active", categoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(patch("/api/admin/subcategories/{id}/toggle-active", subcategoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // 8. Delete product, subcategory, category
        mockMvc.perform(delete("/api/admin/products/{id}", productId))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/admin/subcategories/{id}", subcategoryId))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/admin/categories/{id}", categoryId))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldRejectMismatchedCategoryAndSubcategory() throws Exception {
        String cat1Json = mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CategoryRequestDto.builder().name("Cat One").build())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long cat1Id = objectMapper.readTree(cat1Json).get("id").asLong();

        String cat2Json = mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CategoryRequestDto.builder().name("Cat Two").build())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long cat2Id = objectMapper.readTree(cat2Json).get("id").asLong();

        String subJson = mockMvc.perform(post("/api/subcategories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                SubcategoryRequestDto.builder().categoryId(cat1Id).name("Sub One").build())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long subId = objectMapper.readTree(subJson).get("id").asLong();

        ProductRequestDto mismatched = ProductRequestDto.builder()
                .sku("PARA-BAD-001")
                .name("Mismatched Product")
                .categoryId(cat2Id)
                .subcategoryId(subId)
                .price(new BigDecimal("50.00"))
                .build();

        mockMvc.perform(post("/api/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mismatched)))
                .andExpect(status().isBadRequest());
    }
}
