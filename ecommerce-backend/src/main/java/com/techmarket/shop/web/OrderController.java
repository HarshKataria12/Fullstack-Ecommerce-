package com.techmarket.shop.web;

import com.techmarket.shop.domain.OrderStatus;
import com.techmarket.shop.dto.*;
import com.techmarket.shop.security.AuthUser;
import com.techmarket.shop.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    /** Guests and logged-in users can check out; the cart is read server-side. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CheckoutResponse create(@AuthenticationPrincipal AuthUser principal,
                            @RequestHeader(value = CartController.CART_HEADER, required = false) String cartId,
                            @Valid @RequestBody CreateOrderRequest req) {
        return orders.place(principal, CartController.owner(principal, cartId), req);
    }

    @GetMapping("/myorders")
    List<OrderResponse> mine(@AuthenticationPrincipal AuthUser principal) {
        return orders.myOrders(principal.id());
    }

    @GetMapping("/all")
    OrderPageResponse all(@RequestParam(required = false) OrderStatus status,
                          @RequestParam(defaultValue = "1") int page,
                          @RequestParam(defaultValue = "20") int limit) {
        return orders.listAll(status, page, limit);
    }

    @GetMapping("/stats/dashboard")
    DashboardResponse stats() {
        return orders.stats();
    }

    @GetMapping("/{id}")
    OrderResponse get(@PathVariable Long id, @AuthenticationPrincipal AuthUser principal) {
        return orders.get(id, principal);
    }

    @PutMapping("/{id}/status")
    MessageResponse updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest req) {
        orders.updateStatus(id, req.status());
        return new MessageResponse("Order status updated to " + req.status().json());
    }
}
