package com.example.customer_service;

import com.example.customer_service.dto.BasketItemRequestDto;
import com.example.customer_service.dto.BasketItemUpdateDto;
import com.example.customer_service.dto.LoginRequestDto;
import com.example.customer_service.dto.OrderStatusUpdateDto;
import com.example.customer_service.dto.PlaceOrderRequestDto;
import com.example.customer_service.dto.UserRequestDto;
import com.example.customer_service.entity.OrderStatus;
import com.example.customer_service.repository.BasketRepository;
import com.example.customer_service.repository.OrderRepository;
import com.example.customer_service.repository.UserRepository;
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
class UserBasketOrderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private BasketRepository basketRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        basketRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void shouldRegisterUserManageBasketAndPlaceOrder() throws Exception {
        // 1. Register user
        UserRequestDto userRequest = UserRequestDto.builder()
                .username("sara_dev")
                .email("sara@parashop.com")
                .password("secret123")
                .fullName("Sara Benali")
                .address("12 Rue de Paris")
                .city("Casablanca")
                .postalCode("20000")
                .build();

        String userJson = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("sara_dev"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        Long userId = objectMapper.readTree(userJson).get("id").asLong();

        // 2. Login check (valid & invalid)
        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequestDto("sara@parashop.com", "secret123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId));

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequestDto("sara@parashop.com", "wrong"))))
                .andExpect(status().isBadRequest());

        // 3. Cannot place order with empty basket
        mockMvc.perform(post("/api/orders/user/{userId}", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict());

        // 4. Add items to basket
        BasketItemRequestDto item1 = BasketItemRequestDto.builder()
                .productId(1L)
                .productName("Vitamin C Serum")
                .unitPrice(new BigDecimal("150.00"))
                .quantity(2)
                .build();

        String basketJson = mockMvc.perform(post("/api/baskets/user/{userId}/items", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(item1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.totalAmount").value(300.00))
                .andReturn().getResponse().getContentAsString();
        Long itemId = objectMapper.readTree(basketJson).get("items").get(0).get("id").asLong();

        // 5. Update basket item quantity
        mockMvc.perform(put("/api/baskets/user/{userId}/items/{itemId}", userId, itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new BasketItemUpdateDto(3))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.totalAmount").value(450.00));

        // 6. Place order (command pass) from basket
        PlaceOrderRequestDto orderRequest = PlaceOrderRequestDto.builder()
                .notes("Call before delivery")
                .build();

        String orderJson = mockMvc.perform(post("/api/orders/user/{userId}", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNumber").isString())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(450.00))
                .andExpect(jsonPath("$.shippingAddress").value("12 Rue de Paris"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andReturn().getResponse().getContentAsString();
        Long orderId = objectMapper.readTree(orderJson).get("id").asLong();
        String orderNumber = objectMapper.readTree(orderJson).get("orderNumber").asString();

        // 7. Basket should now be empty
        mockMvc.perform(get("/api/baskets/user/{userId}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0))
                .andExpect(jsonPath("$.totalAmount").value(0.00));

        // 8. Retrieve & manage order
        mockMvc.perform(get("/api/orders/number/{orderNumber}", orderNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId));

        mockMvc.perform(patch("/api/orders/{id}/status", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OrderStatusUpdateDto(OrderStatus.CONFIRMED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(patch("/api/orders/{id}/cancel", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(delete("/api/orders/{id}", orderId))
                .andExpect(status().isNoContent());
    }
}
