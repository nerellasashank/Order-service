package com.cognizant.ecom.service;

import com.cognizant.ecom.exception.ResourceNotFoundException;
import com.cognizant.ecom.model.Order;
import com.cognizant.ecom.model.Shipment;
import com.cognizant.ecom.repository.OrderRepository;
import com.cognizant.ecom.repository.ShipmentRepository;
import com.cognizant.ecom.util.Dtos.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipmentServiceImpl implements ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final OrderRepository    orderRepository;

    @Override
    @Transactional(readOnly = true)
    public ShipmentResponse trackByOrderId(Long orderId) {
        Shipment shipment = shipmentRepository.findByOrderId(orderId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Shipment not found for order: " + orderId));
        return ShipmentResponse.from(shipment);
    }

    @Override
    @Transactional
    public ShipmentResponse updateStatus(Long shipmentId,
                                         UpdateShipmentStatusRequest request) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
            .orElseThrow(() ->
                new ResourceNotFoundException("Shipment", shipmentId));

        Shipment.ShipmentStatus oldStatus = shipment.getStatus();
        shipment.setStatus(request.getStatus());

        // Set timestamps based on status transitions
        if (request.getStatus() == Shipment.ShipmentStatus.DISPATCHED
                && shipment.getShippedAt() == null) {
            shipment.setShippedAt(LocalDateTime.now());
        }
        if (request.getStatus() == Shipment.ShipmentStatus.DELIVERED) {
            shipment.setDeliveredAt(LocalDateTime.now());
            // Also update the order status to DELIVERED
            updateOrderToDelivered(shipment.getOrder().getId());
        }

        Shipment saved = shipmentRepository.save(shipment);
        log.info("Shipment #{} status: {} → {}",
            shipmentId, oldStatus, request.getStatus());

        return ShipmentResponse.from(saved);
    }

    @Override
    @Transactional
    public ShipmentResponse assignTracking(Long shipmentId,
                                            AssignTrackingRequest request) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
            .orElseThrow(() ->
                new ResourceNotFoundException("Shipment", shipmentId));

        shipment.setCarrier(request.getCarrier());
        shipment.setTrackingNumber(request.getTrackingNumber());

        Shipment saved = shipmentRepository.save(shipment);
        log.info("Tracking assigned to shipment #{}: {} / {}",
            shipmentId, request.getCarrier(), request.getTrackingNumber());

        return ShipmentResponse.from(saved);
    }

    private void updateOrderToDelivered(Long orderId) {
        orderRepository.findById(orderId).ifPresent(order -> {
            order.setStatus(Order.OrderStatus.DELIVERED);
            orderRepository.save(order);
            log.info("Order {} marked as DELIVERED", order.getOrderNumber());
        });
    }
}
