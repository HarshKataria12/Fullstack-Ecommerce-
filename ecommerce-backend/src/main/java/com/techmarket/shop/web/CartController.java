package com.techmarket.shop.web;

import com.techmarket.shop.dto.*;
import com.techmarket.shop.security.AuthUser;
import com.techmarket.shop.service.CartOwner;
import com.techmarket.shop.service.CartService;
import com.techmarket.shop.service.PricingService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Redis-backed cart. Logged-in users are identified by their token, guests by an X-Cart-Id header
 * (a UUID the browser generates once and keeps).
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {
    static final String CART_HEADER = "X-Cart-Id";

    private final CartService cart;
    private final PricingService pricing;

    public CartController(CartService cart, PricingService pricing) {
        this.cart = cart;
        this.pricing = pricing;
    }

    @GetMapping
    CartResponse get(@AuthenticationPrincipal AuthUser principal, @RequestHeader(value = CART_HEADER, required = false) String cartId) {
        return cart.get(owner(principal, cartId));
    }

    @PostMapping("/items")
    CartResponse add(@AuthenticationPrincipal AuthUser principal, @RequestHeader(value = CART_HEADER, required = false) String cartId,
                     @Valid @RequestBody CartItemRequest req) {
        return cart.add(owner(principal, cartId), req.productId(), req.qty());
    }

    @PutMapping("/items/{productId}")
    CartResponse setQuantity(@AuthenticationPrincipal AuthUser principal, @RequestHeader(value = CART_HEADER, required = false) String cartId,
                             @PathVariable Long productId, @Valid @RequestBody QuantityRequest req) {
        return cart.setQuantity(owner(principal, cartId), productId, req.qty());
    }

    @DeleteMapping("/items/{productId}")
    CartResponse remove(@AuthenticationPrincipal AuthUser principal, @RequestHeader(value = CART_HEADER, required = false) String cartId,
                        @PathVariable Long productId) {
        return cart.remove(owner(principal, cartId), productId);
    }

    @DeleteMapping
    CartResponse clear(@AuthenticationPrincipal AuthUser principal, @RequestHeader(value = CART_HEADER, required = false) String cartId) {
        return cart.clear(owner(principal, cartId));
    }

    /** After login: moves the anonymous cart into the user's cart. */
    @PostMapping("/merge")
    CartResponse merge(@AuthenticationPrincipal AuthUser principal, @RequestHeader(value = CART_HEADER, required = false) String cartId) {
        CartOwner user = CartOwner.user(principal.id());
        if (cartId == null || cartId.isBlank()) {
            return cart.get(user);
        }
        return cart.merge(CartOwner.guest(cartId), user);
    }

    /** Server-side totals for the current cart (shipping, promo, tax). */
    @GetMapping("/quote")
    QuoteResponse quote(@AuthenticationPrincipal AuthUser principal, @RequestHeader(value = CART_HEADER, required = false) String cartId,
                        @RequestParam(required = false) String shippingMethod, @RequestParam(required = false) String promoCode) {
        CartResponse c = cart.get(owner(principal, cartId));
        return QuoteResponse.from(pricing.quote(c.subtotal(), shippingMethod, promoCode));
    }

    static CartOwner owner(AuthUser principal, String cartId) {
        return principal != null ? CartOwner.user(principal.id()) : CartOwner.guest(cartId);
    }
}
