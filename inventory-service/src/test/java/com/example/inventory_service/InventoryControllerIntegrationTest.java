package com.example.inventory_service;

import com.example.inventory_service.dto.InventoryRequestDto;
import com.example.inventory_service.dto.LowStockEvent;
import com.example.inventory_service.dto.StockAdjustmentDto;
import com.example.inventory_service.repository.InventoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InventoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InventoryRepository inventoryRepository;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void setUp() {
        inventoryRepository.deleteAll();
    }

    @Test
    void shouldManageInventoryDeductTriggerLowStockAndRestock() throws Exception {
        InventoryRequestDto request = InventoryRequestDto.builder()
                .productId(101L)
                .sku("PARA-VITC-001")
                .quantity(25)
                .lowStockThreshold(10)
                .build();

        String createdJson = mockMvc.perform(post("/api/inventories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lowStock").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long id = objectMapper.readTree(createdJson).get("id").asLong();

        mockMvc.perform(get("/api/inventories/product/{productId}/in-stock", 101L).param("quantity", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inStock").value(true));

        StockAdjustmentDto deduct = StockAdjustmentDto.builder().quantity(18).build();
        mockMvc.perform(patch("/api/inventories/product/{productId}/deduct", 101L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deduct)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(7))
                .andExpect(jsonPath("$.lowStock").value(true));

        verify(rabbitTemplate).convertAndSend(
                eq("parashop.notification.exchange"),
                eq("notification.low-stock"),
                any(LowStockEvent.class));

        mockMvc.perform(get("/api/inventories/low-stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        StockAdjustmentDto excessiveDeduct = StockAdjustmentDto.builder().quantity(50).build();
        mockMvc.perform(patch("/api/inventories/product/{productId}/deduct", 101L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(excessiveDeduct)))
                .andExpect(status().isConflict());

        StockAdjustmentDto restock = StockAdjustmentDto.builder().quantity(30).build();
        mockMvc.perform(patch("/api/inventories/product/{productId}/restock", 101L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(restock)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(37))
                .andExpect(jsonPath("$.lowStock").value(false));

        mockMvc.perform(delete("/api/inventories/{id}", id))
                .andExpect(status().isNoContent());
    }
}
