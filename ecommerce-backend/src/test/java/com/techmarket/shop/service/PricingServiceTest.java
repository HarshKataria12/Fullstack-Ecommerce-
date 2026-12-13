package com.techmarket.shop.service;

import com.techmarket.shop.config.AppProperties;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingServiceTest {
    private final PricingService pricing = new PricingService(
            new AppProperties(null, "eur", new BigDecimal("0.15"), null, null, null, null, null));

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    @Test
    void standardShippingAndTaxWithoutPromo() {
        var q = pricing.quote(bd("100.00"), "Standard", null);
        assertThat(q.shippingCost()).isEqualByComparingTo("5.00");
        assertThat(q.tax()).isEqualByComparingTo("15.00");
        assertThat(q.discount()).isEqualByComparingTo("0.00");
        assertThat(q.total()).isEqualByComparingTo("120.00");
    }

    @Test
    void percentagePromoIsCaseInsensitive() {
        var q = pricing.quote(bd("200.00"), "Economy", "welcome10");
        assertThat(q.discount()).isEqualByComparingTo("20.00");
        assertThat(q.shippingCost()).isEqualByComparingTo("0.00");
        assertThat(q.total()).isEqualByComparingTo("210.00"); // 200 - 20 + 30 tax
        assertThat(q.promoCode()).isEqualTo("WELCOME10");
    }

    @Test
    void fixedPromoNeverExceedsSubtotal() {
        var q = pricing.quote(bd("15.00"), "Standard", "SAVE20");
        assertThat(q.discount()).isEqualByComparingTo("15.00");
    }

    @Test
    void freeShippingPromoZeroesShipping() {
        var q = pricing.quote(bd("50.00"), "Expedited", "FREESHIP");
        assertThat(q.shippingCost()).isEqualByComparingTo("0.00");
        assertThat(q.total()).isEqualByComparingTo("57.50");
    }

    @Test
    void taxIsRoundedHalfUpToCents() {
        assertThat(pricing.quote(bd("33.33"), "Economy", null).tax()).isEqualByComparingTo("5.00"); // 4.9995
    }

    @Test
    void rejectsUnknownPromoAndShippingMethod() {
        assertThatThrownBy(() -> pricing.quote(bd("10"), "Standard", "NOPE"))
                .isInstanceOf(ApiException.class).hasMessage("Invalid promo code");
        assertThatThrownBy(() -> pricing.quote(bd("10"), "Teleport", null))
                .isInstanceOf(ApiException.class).hasMessage("Unknown shipping method");
    }
}
