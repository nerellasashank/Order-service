package com.cognizant.ecom.controller;

import com.cognizant.ecom.service.CartService;
import com.cognizant.ecom.util.Dtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * CartControllerTest — Web Layer Tests for CartController
 */
@WebMvcTest(CartController.class)
@DisplayName("CartController Tests")
class CartControllerTest {

    @Autowired private MockMvc      mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean  private CartService  cartService;

    private CartResponse buildEmptyCart() {
        return CartResponse.builder()
            .id(1L).userId(1L).items(List.of())
            .total(BigDecimal.ZERO).totalItems(0).build();
    }

    private CartResponse buildCartWithItem() {
        CartItemResponse item = CartItemResponse.builder()
            .id(1L).productId(100L).productTitle("Test Product")
            .quantity(2).unitPrice(BigDecimal.valueOf(999))
            .subtotal(BigDecimal.valueOf(1998)).build();

        return CartResponse.builder()
            .id(1L).userId(1L).items(List.of(item))
            .total(BigDecimal.valueOf(1998)).totalItems(2).build();
    }

    // ── GET /api/cart ─────────────────────────────────────────

    @Test
    @WithMockUser(username = "test@test.com", roles = "CUSTOMER")
    @DisplayName("GET /api/cart — returns 200 with cart")
    void testGetMyCartReturns200() throws Exception {
        when(cartService.getMyCart(any())).thenReturn(buildEmptyCart());

        mockMvc.perform(get("/api/cart"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    @DisplayName("GET /api/cart — returns 401 when not authenticated")
    void testGetMyCartUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/api/cart"))
            .andExpect(status().isUnauthorized());
    }

    // ── POST /api/cart/items ──────────────────────────────────

    @Test
    @WithMockUser(username = "test@test.com", roles = "CUSTOMER")
    @DisplayName("POST /api/cart/items — returns 200 on success")
    void testAddItemReturns200() throws Exception {
        AddCartItemRequest req = new AddCartItemRequest(
            100L, "Test Product", BigDecimal.valueOf(999), 2);

        when(cartService.addItem(any(), any())).thenReturn(buildCartWithItem());

        mockMvc.perform(post("/api/cart/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req))
                .with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.totalItems").value(2));
    }

    @Test
    @WithMockUser(username = "test@test.com", roles = "CUSTOMER")
    @DisplayName("POST /api/cart/items — returns 400 for missing productId")
    void testAddItemMissingProductIdReturns400() throws Exception {
        AddCartItemRequest req = new AddCartItemRequest(
            null, "Test Product", BigDecimal.valueOf(999), 2);

        mockMvc.perform(post("/api/cart/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req))
                .with(csrf()))
            .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "test@test.com", roles = "CUSTOMER")
    @DisplayName("POST /api/cart/items — returns 400 for zero quantity")
    void testAddItemZeroQuantityReturns400() throws Exception {
        AddCartItemRequest req = new AddCartItemRequest(
            100L, "Product", BigDecimal.valueOf(999), 0);

        mockMvc.perform(post("/api/cart/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req))
                .with(csrf()))
            .andExpect(status().isBadRequest());
    }

    // ── PUT /api/cart/items/{productId} ───────────────────────

    @Test
    @WithMockUser(username = "test@test.com", roles = "CUSTOMER")
    @DisplayName("PUT /api/cart/items/100 — returns 200 on update")
    void testUpdateItemQuantityReturns200() throws Exception {
        UpdateCartItemRequest req = new UpdateCartItemRequest(5);

        when(cartService.updateItemQuantity(any(), any(), any()))
            .thenReturn(buildCartWithItem());

        mockMvc.perform(put("/api/cart/items/100")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req))
                .with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    // ── DELETE /api/cart/items/{productId} ────────────────────

    @Test
    @WithMockUser(username = "test@test.com", roles = "CUSTOMER")
    @DisplayName("DELETE /api/cart/items/100 — returns 200 on remove")
    void testRemoveItemReturns200() throws Exception {
        when(cartService.removeItem(any(), any())).thenReturn(buildEmptyCart());

        mockMvc.perform(delete("/api/cart/items/100").with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    // ── DELETE /api/cart ──────────────────────────────────────

    @Test
    @WithMockUser(username = "test@test.com", roles = "CUSTOMER")
    @DisplayName("DELETE /api/cart — returns 200 on clear")
    void testClearCartReturns200() throws Exception {
        when(cartService.clearCart(any())).thenReturn(buildEmptyCart());

        mockMvc.perform(delete("/api/cart").with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }
}
