package com.techmarket.shop.service;

import com.techmarket.shop.config.AppProperties;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/** The single source of truth for shipping, promo codes, tax and totals (the client never sets prices). */
@Service
public class PricingService {

    public record Quote(BigDecimal subtotal, BigDecimal shippingCost, BigDecimal discount, BigDecimal tax,
                        BigDecimal total, String promoCode, String promoMessage) {
    }

    private static final Map<String, BigDecimal> SHIPPING = Map.of(
            "Standard", new BigDecimal("5.00"),
            "Expedited", new BigDecimal("15.00"),
            "Economy", BigDecimal.ZERO.setScale(2));

    private final BigDecimal taxRate;

    public PricingService(AppProperties props) {
        this.taxRate = props.taxRate();
    }

    public Quote quote(BigDecimal rawSubtotal, String shippingMethod, String promoCode) {
        BigDecimal subtotal = money(rawSubtotal);
        String method = shippingMethod == null || shippingMethod.isBlank() ? "Standard" : shippingMethod;
        BigDecimal shipping = SHIPPING.get(method);
        if (shipping == null) {
            throw ApiException.badRequest("Unknown shipping method");
        }

        BigDecimal discount = BigDecimal.ZERO.setScale(2);
        String appliedCode = null;
        String message = null;
        if (promoCode != null && !promoCode.isBlank()) {
            appliedCode = promoCode.trim().toUpperCase();
            switch (appliedCode) {
                case "WELCOME10" -> {
                    discount = money(subtotal.multiply(new BigDecimal("0.10")));
                    message = "10% discount applied!";
                }
                case "SAVE20" -> {
                    discount = money(subtotal.min(new BigDecimal("20.00")));
                    message = "€20 discount applied!";
                }
                case "FREESHIP" -> {
                    shipping = BigDecimal.ZERO.setScale(2);
                    message = "Free shipping applied!";
                }
                default -> throw ApiException.badRequest("Invalid promo code");
            }
        }

        BigDecimal tax = money(subtotal.multiply(taxRate));
        BigDecimal total = subtotal.add(shipping).subtract(discount).add(tax);
        return new Quote(subtotal, money(shipping), discount, tax, money(total), appliedCode, message);
    }

    private static BigDecimal money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
