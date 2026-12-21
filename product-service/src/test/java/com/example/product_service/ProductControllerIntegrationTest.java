package com.example.product_service;

import com.example.product_service.dto.ProductRequestDto;
import com.example.product_service.repository.ProductRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
    }

    @Test
    void shouldCreateRetrieveUpdateAndDeleteProduct() throws Exception {
        ProductRequestDto request = ProductRequestDto.builder()
                .sku("PARA-VITC-001")
                .name("Vitamin C Serum 30ml")
                .brand("La Roche-Posay")
                .category("Skincare")
                .description("Antioxidant serum for sensitive skin")
                .price(new BigDecimal("249.50"))
                .active(true)
                .build();

        String createdJson = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.sku").value("PARA-VITC-001"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long id = objectMapper.readTree(createdJson).get("id").asLong();

        mockMvc.perform(get("/api/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Vitamin C Serum 30ml"));

        mockMvc.perform(get("/api/products/sku/{sku}", "PARA-VITC-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        mockMvc.perform(get("/api/products").param("category", "skincare"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/products").param("name", "serum"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        ProductRequestDto updateRequest = ProductRequestDto.builder()
                .sku("PARA-VITC-001")
                .name("Vitamin C Serum 50ml")
                .brand("La Roche-Posay")
                .category("Skincare")
                .description("Updated size")
                .price(new BigDecimal("320.00"))
                .active(true)
                .build();

        mockMvc.perform(put("/api/products/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Vitamin C Serum 50ml"))
                .andExpect(jsonPath("$.price").value(320.00));

        mockMvc.perform(delete("/api/products/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnConflictOnDuplicateSkuAndBadRequestOnInvalidInput() throws Exception {
        ProductRequestDto request = ProductRequestDto.builder()
                .sku("PARA-SUN-001")
                .name("SPF 50+ Sunscreen")
                .category("Sun Protection")
                .price(new BigDecimal("180.00"))
                .build();

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());

        ProductRequestDto invalid = ProductRequestDto.builder()
                .sku("")
                .name("")
                .category("")
                .price(new BigDecimal("0.00"))
                .build();

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.sku").exists())
                .andExpect(jsonPath("$.validationErrors.price").exists());
    }
}
