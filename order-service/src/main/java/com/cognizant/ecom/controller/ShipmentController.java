package com.cognizant.ecom.controller;

import com.cognizant.ecom.service.ShipmentService;
import com.cognizant.ecom.util.ApiResponse;
import com.cognizant.ecom.util.Dtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * ShipmentController — REST API for Shipment tracking
 *
 * Base URL: /api/shipments
 *
 * Endpoints:
 *   GET /api/shipments/order/{orderId}        → track shipment
 *   PUT /api/shipments/{id}/status            → update status (MANAGER/ADMIN)
 *   PUT /api/shipments/{id}/tracking          → assign tracking (MANAGER/ADMIN)
 */
@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
@Tag(name = "Shipments", description = "Shipment tracking and management")
@SecurityRequirement(name = "bearerAuth")
public class ShipmentController {

    private final ShipmentService shipmentService;

    /**
     * GET /api/shipments/order/{orderId}
     * Track shipment for a specific order.
     * Any authenticated user can track.
     */
    @GetMapping("/order/{orderId}")
    @Operation(summary = "Track shipment by order ID")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<ShipmentResponse>> trackShipment(
            @PathVariable Long orderId) {
        ShipmentResponse shipment = shipmentService.trackByOrderId(orderId);
        return ResponseEntity.ok(
            ApiResponse.success("Shipment found", shipment));
    }

    /**
     * PUT /api/shipments/{id}/status
     * Update shipment status.
     * MANAGER or ADMIN role required.
     */
    @PutMapping("/{id}/status")
    @Operation(summary = "Update shipment status (Manager/Admin)")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<ShipmentResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateShipmentStatusRequest request) {
        ShipmentResponse shipment = shipmentService.updateStatus(id, request);
        return ResponseEntity.ok(
            ApiResponse.success(
                "Shipment status updated to " + shipment.getStatus(),
                shipment));
    }

    /**
     * PUT /api/shipments/{id}/tracking
     * Assign carrier and tracking number.
     * MANAGER or ADMIN role required.
     */
    @PutMapping("/{id}/tracking")
    @Operation(summary = "Assign tracking details (Manager/Admin)")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<ShipmentResponse>> assignTracking(
            @PathVariable Long id,
            @Valid @RequestBody AssignTrackingRequest request) {
        ShipmentResponse shipment = shipmentService.assignTracking(id, request);
        return ResponseEntity.ok(
            ApiResponse.success("Tracking details assigned", shipment));
    }
}
