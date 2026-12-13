package com.techmarket.shop.dto;

import com.techmarket.shop.domain.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id, String orderNumber, OrderStatus status,
        BigDecimal subtotal, BigDecimal shippingCost, BigDecimal tax, BigDecimal discount, BigDecimal total,
        String promoCode, ShippingAddressDto shippingAddress,
        PaymentMethod paymentMethod, String paymentMethodLabel, PaymentStatus paymentStatus,
        Instant createdAt, String userName, List<OrderItemResponse> items) {

    public static OrderResponse from(Order o) {
        ShippingAddressDto address = new ShippingAddressDto(
                o.getShippingFirstName(), o.getShippingLastName(), o.getShippingEmail(), o.getShippingPhone(),
                o.getShippingAddress(), o.getShippingCity(), o.getShippingState(), o.getShippingPostalCode(),
                o.getShippingCountry(), o.getShippingMethod());
        return new OrderResponse(
                o.getId(), o.getOrderNumber(), o.getStatus(),
                o.getSubtotal(), o.getShippingCost(), o.getTax(), o.getDiscount(), o.getTotal(),
                o.getPromoCode(), address,
                o.getPaymentMethod(), o.getPaymentMethod().label(), o.getPaymentStatus(),
                o.getCreatedAt(), o.getUser() == null ? null : o.getUser().getName(),
                o.getItems().stream().map(OrderItemResponse::from).toList());
    }
}
