package com.cognizant.ecom.service;

import com.cognizant.ecom.exception.ResourceNotFoundException;
import com.cognizant.ecom.exception.ValidationException;
import com.cognizant.ecom.model.Cart;
import com.cognizant.ecom.model.CartItem;
import com.cognizant.ecom.repository.CartItemRepository;
import com.cognizant.ecom.repository.CartRepository;
import com.cognizant.ecom.util.Dtos.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CartServiceImpl — Business Logic for Cart
 *
 * @Transactional — every method runs inside a DB transaction.
 * If any step fails, all DB changes are rolled back.
 * readOnly = true on GET methods — better DB performance.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository     cartRepository;
    private final CartItemRepository cartItemRepository;

    @Override
    @Transactional(readOnly = true)
    public CartResponse getMyCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return CartResponse.from(cart);
    }

    @Override
    @Transactional
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        // Validation
        if (request.getQuantity() <= 0)
            throw new ValidationException("Quantity must be at least 1.");
        if (request.getUnitPrice().signum() <= 0)
            throw new ValidationException("Price must be greater than 0.");

        Cart cart = getOrCreateCart(userId);

        // If product already in cart — increase quantity
        cartItemRepository.findByCartIdAndProductId(
                cart.getId(), request.getProductId())
            .ifPresentOrElse(
                existingItem -> {
                    int newQty = existingItem.getQuantity() + request.getQuantity();
                    if (newQty > 100)
                        throw new ValidationException(
                            "Total quantity cannot exceed 100 for one product.");
                    existingItem.setQuantity(newQty);
                    cartItemRepository.save(existingItem);
                    log.debug("Updated cart item qty: productId={}, newQty={}",
                        request.getProductId(), newQty);
                },
                () -> {
                    // Product not in cart — add new item
                    CartItem newItem = CartItem.builder()
                        .cart(cart)
                        .productId(request.getProductId())
                        .productTitle(request.getProductTitle())
                        .quantity(request.getQuantity())
                        .unitPrice(request.getUnitPrice())
                        .build();
                    cartItemRepository.save(newItem);
                    log.debug("Added new cart item: productId={}",
                        request.getProductId());
                }
            );

        // Reload cart with updated items
        Cart updatedCart = cartRepository.findByUserIdWithItems(userId)
            .orElseThrow();
        return CartResponse.from(updatedCart);
    }

    @Override
    @Transactional
    public CartResponse updateItemQuantity(Long userId, Long productId,
                                           UpdateCartItemRequest request) {
        Cart cart = cartRepository.findByUserId(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Cart not found"));

        CartItem item = cartItemRepository
            .findByCartIdAndProductId(cart.getId(), productId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Product not found in cart: " + productId));

        item.setQuantity(request.getQuantity());
        cartItemRepository.save(item);
        log.debug("Updated cart item: productId={}, qty={}",
            productId, request.getQuantity());

        Cart updatedCart = cartRepository.findByUserIdWithItems(userId).orElseThrow();
        return CartResponse.from(updatedCart);
    }

    @Override
    @Transactional
    public CartResponse removeItem(Long userId, Long productId) {
        Cart cart = cartRepository.findByUserId(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Cart not found"));

        if (!cartItemRepository.existsByCartIdAndProductId(cart.getId(), productId)) {
            throw new ResourceNotFoundException(
                "Product not found in cart: " + productId);
        }

        cartItemRepository.deleteByCartIdAndProductId(cart.getId(), productId);
        log.debug("Removed cart item: userId={}, productId={}", userId, productId);

        Cart updatedCart = cartRepository.findByUserIdWithItems(userId).orElseThrow();
        return CartResponse.from(updatedCart);
    }

    @Override
    @Transactional
    public CartResponse clearCart(Long userId) {
        Cart cart = cartRepository.findByUserId(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Cart not found"));

        cartItemRepository.deleteAllByCartId(cart.getId());
        log.debug("Cleared cart: userId={}", userId);

        Cart updatedCart = cartRepository.findByUserIdWithItems(userId).orElseThrow();
        return CartResponse.from(updatedCart);
    }

    // ── Internal helper — used by OrderService too ────────────

    /**
     * Gets existing cart or creates a new empty one.
     * Public so OrderService can call it during checkout.
     */
    @Transactional
    public Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserIdWithItems(userId)
            .orElseGet(() -> {
                Cart newCart = Cart.builder()
                    .userId(userId)
                    .build();
                Cart saved = cartRepository.save(newCart);
                log.debug("Created new cart for userId={}", userId);
                return saved;
            });
    }
}
