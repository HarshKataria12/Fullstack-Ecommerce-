package com.techmarket.shop.dto;

import com.techmarket.shop.service.PricingService;

import java.math.BigDecimal;

public record QuoteResponse(BigDecimal subtotal, BigDecimal shippingCost, BigDecimal discount, BigDecimal tax,
                            BigDecimal total, String promoCode, String promoMessage) {
    public static QuoteResponse from(PricingService.Quote q) {
        return new QuoteResponse(q.subtotal(), q.shippingCost(), q.discount(), q.tax(), q.total(),
                q.promoCode(), q.promoMessage());
    }
}
