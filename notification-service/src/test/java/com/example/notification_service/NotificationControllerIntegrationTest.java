package com.example.notification_service;

import com.example.notification_service.dto.LowStockEvent;
import com.example.notification_service.dto.NotificationRequestDto;
import com.example.notification_service.messaging.LowStockEventListener;
import com.example.notification_service.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private LowStockEventListener lowStockEventListener;

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();
    }

    @Test
    void shouldConsumeLowStockEventAndSupportNotificationEndpoints() throws Exception {
        LowStockEvent event = LowStockEvent.builder()
                .productId(101L)
                .sku("PARA-VITC-001")
                .currentQuantity(4)
                .lowStockThreshold(10)
                .message("Low stock alert for PARA-VITC-001")
                .timestamp(LocalDateTime.now())
                .build();

        lowStockEventListener.handleLowStockEvent(event);

        mockMvc.perform(get("/api/notifications").param("type", "LOW_STOCK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("UNREAD"))
                .andExpect(jsonPath("$[0].sku").value("PARA-VITC-001"));

        NotificationRequestDto request = NotificationRequestDto.builder()
                .type("ORDER_CONFIRMATION")
                .recipient("amine@example.com")
                .subject("Order Confirmed")
                .message("Your ParaShop order has been confirmed.")
                .build();

        String createdJson = mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("UNREAD"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long id = objectMapper.readTree(createdJson).get("id").asLong();

        mockMvc.perform(patch("/api/notifications/{id}/read", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READ"));

        mockMvc.perform(get("/api/notifications").param("status", "READ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(delete("/api/notifications/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/notifications/{id}", id))
                .andExpect(status().isNotFound());
    }
}
