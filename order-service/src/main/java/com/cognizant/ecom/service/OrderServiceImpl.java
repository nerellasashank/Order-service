package com.cognizant.ecom.service;

import com.cognizant.ecom.exception.ResourceNotFoundException;
import com.cognizant.ecom.exception.ValidationException;
import com.cognizant.ecom.model.Cart;
import com.cognizant.ecom.model.Order;
import com.cognizant.ecom.model.Order.OrderStatus;
import com.cognizant.ecom.model.OrderLine;
import com.cognizant.ecom.model.Shipment;
import com.cognizant.ecom.repository.CartItemRepository;
import com.cognizant.ecom.repository.CartRepository;
import com.cognizant.ecom.repository.OrderRepository;
import com.cognizant.ecom.repository.ShipmentRepository;
import com.cognizant.ecom.util.Dtos.*;
import com.cognizant.ecom.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * OrderServiceImpl — Business Logic for Orders
 *
 * CHECKOUT FLOW:
 *   1. Load cart and validate not empty
 *   2. Convert cart items → order lines (price snapshot)
 *   3. Calculate total amount
 *   4. Save order with status PENDING_PAYMENT
 *   5. Clear the cart
 *   6. Return order response
 *
 * NOTE: Stock reservation would call Catalog Service here.
 * For now we mock it — in full microservices it's a REST call.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository    orderRepository;
    private final CartRepository     cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ShipmentRepository shipmentRepository;

    @Override
    @Transactional
    public OrderResponse placeOrder(Long userId, CheckoutRequest request) {
        // 1. Validate shipping address
        if (request.getShippingAddress() == null
                || request.getShippingAddress().isBlank()) {
            throw new ValidationException("Shipping address is required.");
        }

        // 2. Load cart and validate not empty
        Cart cart = cartRepository.findByUserIdWithItems(userId)
            .orElseThrow(() ->
                new ValidationException("Your cart is empty. Add items first."));

        if (cart.isEmpty()) {
            throw new ValidationException(
                "Your cart is empty. Add items before checkout.");
        }

        // 3. Convert cart items → order lines (snapshot prices)
        List<OrderLine> orderLines = cart.getItems().stream()
            .map(item -> OrderLine.builder()
                .productId(item.getProductId())
                .productTitle(item.getProductTitle())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .lineTotal(item.getSubtotal())
                .build())
            .collect(Collectors.toList());

        // 4. Calculate total
        var totalAmount = cart.getTotal();

        // 5. Build and save order
        Order order = Order.builder()
            .userId(userId)
            .status(OrderStatus.PENDING_PAYMENT)
            .totalAmount(totalAmount)
            .shippingAddress(request.getShippingAddress().trim())
            .notes(request.getNotes())
            .build();

        // Link lines to order
        orderLines.forEach(line -> line.setOrder(order));
        order.setLines(orderLines);

        Order savedOrder = orderRepository.save(order);
        log.info("Order placed: {} | userId={} | total={}",
            savedOrder.getOrderNumber(), userId, totalAmount);

        // 6. Clear the cart after successful checkout
        cartItemRepository.deleteAllByCartId(cart.getId());

        return OrderResponse.from(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId, Long userId) {
        Order order = orderRepository.findByIdWithLines(orderId)
            .orElseThrow(() ->
                new ResourceNotFoundException("Order", orderId));

        // Security: customer can only view their own order
        if (!order.getUserId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new ValidationException(
                "You do not have permission to view this order.");
        }

        return OrderResponse.from(order);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> getMyOrders(Long userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable)
            .map(OrderResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        return orderRepository.findAllByOrderByCreatedAtDesc(pageable)
            .map(OrderResponse::from);
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(Long orderId, Long userId) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() ->
                new ResourceNotFoundException("Order", orderId));

        // Security: only owner or admin can cancel
        if (!order.getUserId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new ValidationException(
                "You do not have permission to cancel this order.");
        }

        // Business rule: only PENDING_PAYMENT orders can be cancelled
        if (!order.canBeCancelled()) {
            throw new ValidationException(
                "Only PENDING_PAYMENT orders can be cancelled. " +
                "Current status: " + order.getStatus());
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order saved = orderRepository.save(order);
        log.info("Order cancelled: {} | userId={}", order.getOrderNumber(), userId);

        return OrderResponse.from(saved);
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(Long orderId,
                                           UpdateOrderStatusRequest request) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() ->
                new ResourceNotFoundException("Order", orderId));

        OrderStatus oldStatus = order.getStatus();
        order.setStatus(request.getStatus());

        // When order becomes PROCESSING — create shipment automatically
        if (request.getStatus() == OrderStatus.PROCESSING
                && !shipmentRepository.existsByOrderId(orderId)) {
            Shipment shipment = Shipment.builder()
                .order(order)
                .status(Shipment.ShipmentStatus.PROCESSING)
                .shippingAddress(order.getShippingAddress())
                .build();
            shipmentRepository.save(shipment);
            log.info("Auto-created shipment for order: {}",
                order.getOrderNumber());
        }

        Order saved = orderRepository.save(order);
        log.info("Order status updated: {} | {} → {}",
            order.getOrderNumber(), oldStatus, request.getStatus());

        return OrderResponse.from(saved);
    }
}
