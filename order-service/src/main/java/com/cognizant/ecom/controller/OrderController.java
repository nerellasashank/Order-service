package com.cognizant.ecom.controller;

import com.cognizant.ecom.service.OrderService;
import com.cognizant.ecom.util.ApiResponse;
import com.cognizant.ecom.util.Dtos.*;
import com.cognizant.ecom.util.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * OrderController — REST API for Order operations
 *
 * Base URL: /api/orders
 *
 * Endpoints:
 *   POST   /api/orders              → checkout (place order)
 *   GET    /api/orders              → my orders (paginated)
 *   GET    /api/orders/{id}         → order detail
 *   PUT    /api/orders/{id}/cancel  → cancel order
 *   GET    /api/orders/admin/all    → all orders (ADMIN)
 *   PUT    /api/orders/admin/{id}/status → update status (ADMIN)
 */
@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order placement and management")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;

    /**
     * POST /api/orders
     * Checkout — converts cart to order.
     * Returns 201 Created with the new order.
     */
    @PostMapping
    @Operation(summary = "Place order (checkout cart)")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<OrderResponse>> placeOrder(
            @Valid @RequestBody CheckoutRequest request) {
        Long userId = SecurityUtil.getCurrentUserId();
        OrderResponse order = orderService.placeOrder(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(
                "Order placed successfully! Order #" + order.getOrderNumber(),
                order));
    }

    /**
     * GET /api/orders?page=0&size=10
     * Get my orders with pagination.
     */
    @GetMapping
    @Operation(summary = "Get my orders (paginated)")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getMyOrders(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        Long userId = SecurityUtil.getCurrentUserId();
        Pageable pageable = PageRequest.of(page, size,
            Sort.by("createdAt").descending());
        Page<OrderResponse> orders = orderService.getMyOrders(userId, pageable);
        return ResponseEntity.ok(
            ApiResponse.success("Orders retrieved", orders));
    }

    /**
     * GET /api/orders/{id}
     * Get specific order details.
     * Customer can only see their own order.
     * Admin can see any order.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get order by ID")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderById(
            @PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        OrderResponse order = orderService.getOrderById(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Order found", order));
    }

    /**
     * PUT /api/orders/{id}/cancel
     * Cancel a PENDING_PAYMENT order.
     * Only order owner or ADMIN can cancel.
     */
    @PutMapping("/{id}/cancel")
    @Operation(summary = "Cancel order")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelOrder(
            @PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        OrderResponse order = orderService.cancelOrder(id, userId);
        return ResponseEntity.ok(
            ApiResponse.success("Order cancelled successfully", order));
    }

    // ── Admin Endpoints ───────────────────────────────────────

    /**
     * GET /api/orders/admin/all?page=0&size=20
     * View ALL orders across all users.
     * ADMIN role required.
     */
    @GetMapping("/admin/all")
    @Operation(summary = "Get all orders (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getAllOrders(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size,
            Sort.by("createdAt").descending());
        Page<OrderResponse> orders = orderService.getAllOrders(pageable);
        return ResponseEntity.ok(
            ApiResponse.success("All orders retrieved", orders));
    }

    /**
     * PUT /api/orders/admin/{id}/status
     * Update order status.
     * ADMIN role required.
     */
    @PutMapping("/admin/{id}/status")
    @Operation(summary = "Update order status (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        OrderResponse order = orderService.updateOrderStatus(id, request);
        return ResponseEntity.ok(
            ApiResponse.success("Order status updated to " + order.getStatus(),
                order));
    }
}
