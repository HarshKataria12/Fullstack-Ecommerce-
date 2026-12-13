package com.techmarket.shop.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StripeKeyGuardTest {
    @Test
    void acceptsTestKeys() {
        assertThatCode(() -> StripePaymentGateway.requireTestKey("sk_test_abc123")).doesNotThrowAnyException();
        assertThatCode(() -> StripePaymentGateway.requireTestKey(" rk_test_abc123 ")).doesNotThrowAnyException();
    }

    @Test
    void refusesLiveAndMalformedKeys() {
        assertThatThrownBy(() -> StripePaymentGateway.requireTestKey("sk_live_abc123"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("TEST key");
        assertThatThrownBy(() -> StripePaymentGateway.requireTestKey("rk_live_abc123"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> StripePaymentGateway.requireTestKey("whatever"))
                .isInstanceOf(IllegalStateException.class);
    }
}
