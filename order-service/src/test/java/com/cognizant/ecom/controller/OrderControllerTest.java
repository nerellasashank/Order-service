package com.cognizant.ecom.controller;

import com.cognizant.ecom.model.Order.OrderStatus;
import com.cognizant.ecom.service.OrderService;
import com.cognizant.ecom.util.Dtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * OrderControllerTest — Web Layer Tests
 *
 * @WebMvcTest loads only the web layer (controllers + filters).
 * Does NOT load service/repository beans — uses @MockBean instead.
 * Uses MockMvc to make HTTP calls without starting a real server.
 *
 * @WithMockUser — simulates a logged-in user for Spring Security.
 */
@WebMvcTest(OrderController.class)
@DisplayName("OrderController Tests")
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderService orderService;

    private OrderResponse buildSampleOrder() {
        return OrderResponse.builder()
            .id(1L)
            .orderNumber("ORD-TEST0001")
            .userId(1L)
            .status(OrderStatus.PENDING_PAYMENT)
            .totalAmount(BigDecimal.valueOf(1999))
            .currency("INR")
            .shippingAddress("123 Test Street")
            .lines(List.of())
            .createdAt(LocalDateTime.now())
            .build();
    }

    // ── POST /api/orders Tests ────────────────────────────────

    @Test
    @WithMockUser(username = "test@test.com", roles = "CUSTOMER")
    @DisplayName("POST /api/orders — returns 201 Created on success")
    void testPlaceOrderReturns201() throws Exception {
        CheckoutRequest request = new CheckoutRequest(
            "123 Main Street, Chennai - 600001", null);

        when(orderService.placeOrder(any(), any()))
            .thenReturn(buildSampleOrder());

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(csrf()))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.orderNumber").value("ORD-TEST0001"))
            .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"));
    }

    @Test
    @WithMockUser(username = "test@test.com", roles = "CUSTOMER")
    @DisplayName("POST /api/orders — returns 400 for blank shipping address")
    void testPlaceOrderBlankAddressReturns400() throws Exception {
        CheckoutRequest request = new CheckoutRequest("", null);

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(csrf()))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/orders — returns 401 when not authenticated")
    void testPlaceOrderUnauthenticatedReturns401() throws Exception {
        CheckoutRequest request = new CheckoutRequest("123 Street", null);

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isUnauthorized());
    }

    // ── GET /api/orders Tests ─────────────────────────────────

    @Test
    @WithMockUser(username = "test@test.com", roles = "CUSTOMER")
    @DisplayName("GET /api/orders — returns 200 with paginated orders")
    void testGetMyOrdersReturns200() throws Exception {
        when(orderService.getMyOrders(any(), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(buildSampleOrder())));

        mockMvc.perform(get("/api/orders"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    // ── GET /api/orders/{id} Tests ────────────────────────────

    @Test
    @WithMockUser(username = "test@test.com", roles = "CUSTOMER")
    @DisplayName("GET /api/orders/1 — returns 200 with order details")
    void testGetOrderByIdReturns200() throws Exception {
        when(orderService.getOrderById(eq(1L), any()))
            .thenReturn(buildSampleOrder());

        mockMvc.perform(get("/api/orders/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.id").value(1));
    }

    // ── Admin Tests ───────────────────────────────────────────

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    @DisplayName("GET /api/orders/admin/all — Admin can see all orders")
    void testGetAllOrdersAdminReturns200() throws Exception {
        when(orderService.getAllOrders(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(buildSampleOrder())));

        mockMvc.perform(get("/api/orders/admin/all"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @WithMockUser(username = "customer@test.com", roles = "CUSTOMER")
    @DisplayName("GET /api/orders/admin/all — Customer gets 403 Forbidden")
    void testGetAllOrdersCustomerForbidden() throws Exception {
        mockMvc.perform(get("/api/orders/admin/all"))
            .andExpect(status().isForbidden());
    }
}
