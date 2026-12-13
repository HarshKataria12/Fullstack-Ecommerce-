package com.techmarket.shop.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum PaymentMethod {
    /** Card payment through Stripe Checkout (test mode). */
    STRIPE("stripe", "Card (Stripe)"),
    COD("cod", "Cash on Delivery");

    private final String code;
    private final String label;

    PaymentMethod(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @JsonValue
    public String code() {
        return code;
    }

    public String label() {
        return label;
    }

    @JsonCreator
    public static PaymentMethod fromJson(String value) {
        if (value == null) return null;
        for (PaymentMethod m : values()) {
            if (m.code.equalsIgnoreCase(value.trim())) return m;
        }
        throw new IllegalArgumentException("Unsupported payment method: " + value);
    }
}
