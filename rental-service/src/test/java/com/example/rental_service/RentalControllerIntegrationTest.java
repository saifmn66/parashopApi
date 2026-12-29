package com.example.rental_service;

import com.example.rental_service.dto.RentalRequestDto;
import com.example.rental_service.entity.Rental;
import com.example.rental_service.entity.RentalMaterial;
import com.example.rental_service.entity.RentalStatus;
import com.example.rental_service.messaging.RentalEventPublisher;
import com.example.rental_service.repository.RentalMaterialRepository;
import com.example.rental_service.repository.RentalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RentalControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RentalMaterialRepository materialRepository;

    @Autowired
    private RentalRepository rentalRepository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private RentalEventPublisher eventPublisher;

    private RentalMaterial wheelchair;

    @BeforeEach
    void setUp() {
        rentalRepository.deleteAll();
        materialRepository.deleteAll();
        wheelchair = materialRepository.save(RentalMaterial.builder()
                .name("Fauteuil roulant manuel")
                .description("Fauteuil pliant")
                .brand("Invacare")
                .category("Mobilité")
                .dailyPrice(new BigDecimal("15.00"))
                .weeklyPrice(new BigDecimal("90.00"))
                .monthlyPrice(new BigDecimal("320.00"))
                .depositAmount(new BigDecimal("150.00"))
                .totalQuantity(5)
                .active(true)
                .build());
    }

    @Test
    void publicCanBrowseMaterialsAndCheckAvailability() throws Exception {
        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = LocalDate.now().plusDays(5);

        mockMvc.perform(get("/api/rentals/materials"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Fauteuil roulant manuel"));

        mockMvc.perform(get("/api/rentals/materials/{id}/availability", wheelchair.getId())
                        .param("startDate", start.toString())
                        .param("endDate", end.toString())
                        .param("quantity", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.availableQuantity").value(5))
                .andExpect(jsonPath("$.durationDays").value(5))
                .andExpect(jsonPath("$.estimatedRentalPrice").value(225.00))
                .andExpect(jsonPath("$.depositAmount").value(450.00));
    }

    @Test
    void customerCannotAccessAdminEndpointsOrOtherCustomersRentals() throws Exception {
        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = LocalDate.now().plusDays(3);

        RentalRequestDto request = RentalRequestDto.builder()
                .materialId(wheelchair.getId())
                .quantity(2)
                .startDate(start)
                .endDate(end)
                .build();

        String created = mockMvc.perform(post("/api/rentals")
                        .with(jwt().jwt(j -> j.subject("user-a"))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value("user-a"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();

        Long rentalId = objectMapper.readTree(created).get("id").asLong();

        // user-b cannot read user-a's rental
        mockMvc.perform(get("/api/rentals/{id}", rentalId)
                        .with(jwt().jwt(j -> j.subject("user-b"))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());

        // user-b cannot cancel user-a's rental
        mockMvc.perform(patch("/api/rentals/{id}/cancel", rentalId)
                        .with(jwt().jwt(j -> j.subject("user-b"))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());

        // USER cannot access admin endpoint
        mockMvc.perform(get("/api/rentals/admin")
                        .with(jwt().jwt(j -> j.subject("user-a"))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void preventsOverbookingAcrossOverlappingRangesAndAllowsNonOverlapping() throws Exception {
        LocalDate d1 = LocalDate.now().plusDays(10);
        LocalDate d3 = LocalDate.now().plusDays(12);
        LocalDate d4 = LocalDate.now().plusDays(13);
        LocalDate d6 = LocalDate.now().plusDays(15);

        // Book 4 out of 5 units for [d1, d3]
        RentalRequestDto first = RentalRequestDto.builder()
                .materialId(wheelchair.getId())
                .quantity(4)
                .startDate(d1)
                .endDate(d3)
                .build();

        mockMvc.perform(post("/api/rentals")
                        .with(jwt().jwt(j -> j.subject("cust-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());

        // Overlapping booking for 2 units should fail (4 + 2 > 5)
        RentalRequestDto overlapping = RentalRequestDto.builder()
                .materialId(wheelchair.getId())
                .quantity(2)
                .startDate(d1.plusDays(1))
                .endDate(d4)
                .build();

        mockMvc.perform(post("/api/rentals")
                        .with(jwt().jwt(j -> j.subject("cust-2"))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overlapping)))
                .andExpect(status().isConflict());

        // Non-overlapping booking for 4 units on [d4, d6] should succeed
        RentalRequestDto nonOverlapping = RentalRequestDto.builder()
                .materialId(wheelchair.getId())
                .quantity(4)
                .startDate(d4)
                .endDate(d6)
                .build();

        mockMvc.perform(post("/api/rentals")
                        .with(jwt().jwt(j -> j.subject("cust-2"))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(nonOverlapping)))
                .andExpect(status().isCreated());

        // Total stock on material must never be decremented
        assertEquals(5, materialRepository.findById(wheelchair.getId()).orElseThrow().getTotalQuantity());
    }

    @Test
    void expiredPendingReservationDoesNotBlockStock() throws Exception {
        LocalDate start = LocalDate.now().plusDays(2);
        LocalDate end = LocalDate.now().plusDays(4);

        rentalRepository.save(Rental.builder()
                .customerId("expired-user")
                .material(wheelchair)
                .quantity(5)
                .startDate(start)
                .endDate(end)
                .dailyPriceAtBooking(wheelchair.getDailyPrice())
                .totalPrice(new BigDecimal("225.00"))
                .depositAmount(new BigDecimal("750.00"))
                .status(RentalStatus.PENDING)
                .expiresAt(LocalDateTime.now().minusMinutes(5))
                .build());

        mockMvc.perform(get("/api/rentals/materials/{id}/availability", wheelchair.getId())
                        .param("startDate", start.toString())
                        .param("endDate", end.toString())
                        .param("quantity", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.availableQuantity").value(5));
    }

    @Test
    void adminFullLifecycleAndOverdueDetection() throws Exception {
        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = LocalDate.now().plusDays(3);

        RentalRequestDto request = RentalRequestDto.builder()
                .materialId(wheelchair.getId())
                .quantity(1)
                .startDate(start)
                .endDate(end)
                .build();

        String created = mockMvc.perform(post("/api/rentals")
                        .with(jwt().jwt(j -> j.subject("cust-life"))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long rentalId = objectMapper.readTree(created).get("id").asLong();

        // Approve
        mockMvc.perform(patch("/api/rentals/admin/{id}/approve", rentalId)
                        .with(jwt().jwt(j -> j.subject("admin-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // Activate
        mockMvc.perform(patch("/api/rentals/admin/{id}/activate", rentalId)
                        .with(jwt().jwt(j -> j.subject("admin-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Simulate past end date and detect overdue
        Rental active = rentalRepository.findById(rentalId).orElseThrow();
        active.setStartDate(LocalDate.now().minusDays(5));
        active.setEndDate(LocalDate.now().minusDays(1));
        rentalRepository.save(active);

        mockMvc.perform(post("/api/rentals/admin/detect-overdue")
                        .with(jwt().jwt(j -> j.subject("admin-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.markedOverdue").value(1));

        // Complete from OVERDUE
        mockMvc.perform(patch("/api/rentals/admin/{id}/complete", rentalId)
                        .with(jwt().jwt(j -> j.subject("admin-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }
}
