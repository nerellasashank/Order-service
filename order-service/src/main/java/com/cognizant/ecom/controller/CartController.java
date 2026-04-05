package com.cognizant.ecom.controller;

import com.cognizant.ecom.service.CartService;
import com.cognizant.ecom.util.ApiResponse;
import com.cognizant.ecom.util.Dtos.*;
import com.cognizant.ecom.util.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * CartController — REST API for Cart operations
 *
 * Base URL: /api/cart
 * All endpoints require authentication (valid JWT).
 * Each user only sees their own cart.
 *
 * @PreAuthorize("isAuthenticated()") — any logged-in user
 */
@Slf4j
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@Tag(name = "Cart", description = "Shopping cart management")
@SecurityRequirement(name = "bearerAuth")
public class CartController {

    private final CartService cartService;

    /**
     * GET /api/cart
     * View current user's cart.
     */
    @GetMapping
    @Operation(summary = "Get my cart")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CartResponse>> getMyCart() {
        Long userId = SecurityUtil.getCurrentUserId();
        CartResponse cart = cartService.getMyCart(userId);
        return ResponseEntity.ok(ApiResponse.success("Cart retrieved", cart));
    }

    /**
     * POST /api/cart/items
     * Add a product to the cart.
     * If product already in cart, quantity is increased.
     */
    @PostMapping("/items")
    @Operation(summary = "Add item to cart")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CartResponse>> addItem(
            @Valid @RequestBody AddCartItemRequest request) {
        Long userId = SecurityUtil.getCurrentUserId();
        CartResponse cart = cartService.addItem(userId, request);
        return ResponseEntity.ok(
            ApiResponse.success("Item added to cart", cart));
    }

    /**
     * PUT /api/cart/items/{productId}
     * Update quantity of an existing cart item.
     */
    @PutMapping("/items/{productId}")
    @Operation(summary = "Update item quantity")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CartResponse>> updateItemQuantity(
            @PathVariable Long productId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        Long userId = SecurityUtil.getCurrentUserId();
        CartResponse cart = cartService.updateItemQuantity(
            userId, productId, request);
        return ResponseEntity.ok(
            ApiResponse.success("Cart item updated", cart));
    }

    /**
     * DELETE /api/cart/items/{productId}
     * Remove a specific product from cart.
     */
    @DeleteMapping("/items/{productId}")
    @Operation(summary = "Remove item from cart")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CartResponse>> removeItem(
            @PathVariable Long productId) {
        Long userId = SecurityUtil.getCurrentUserId();
        CartResponse cart = cartService.removeItem(userId, productId);
        return ResponseEntity.ok(
            ApiResponse.success("Item removed from cart", cart));
    }

    /**
     * DELETE /api/cart
     * Clear all items from cart.
     */
    @DeleteMapping
    @Operation(summary = "Clear entire cart")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CartResponse>> clearCart() {
        Long userId = SecurityUtil.getCurrentUserId();
        CartResponse cart = cartService.clearCart(userId);
        return ResponseEntity.ok(ApiResponse.success("Cart cleared", cart));
    }
}
