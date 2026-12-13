package com.techmarket.shop.service;

import com.techmarket.shop.domain.Order;

/** Port to the payment provider; Stripe is the only implementation, tests plug in a fake. */
public interface PaymentGateway {

    boolean enabled();

    CheckoutSession createCheckoutSession(Order order, String successUrl, String cancelUrl);

    /** Authoritative state straight from the provider. */
    SessionState retrieveSession(String sessionId);

    /** Best effort: stops a still-open session from being paid later. */
    void expireSession(String sessionId);

    /** Verifies the webhook signature and returns the checkout session id the event is about (or null). */
    WebhookEvent verifyWebhook(String payload, String signatureHeader);

    record CheckoutSession(String id, String url) {
    }

    /** status: open | complete | expired. paymentStatus: paid | unpaid | no_payment_required. */
    record SessionState(String id, String status, String paymentStatus, String paymentIntentId) {
        public boolean paid() {
            return "paid".equals(paymentStatus) || "no_payment_required".equals(paymentStatus);
        }

        public boolean expired() {
            return "expired".equals(status);
        }
    }

    record WebhookEvent(String type, String sessionId) {
    }
}
