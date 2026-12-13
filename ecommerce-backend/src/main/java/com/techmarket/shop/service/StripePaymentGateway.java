package com.techmarket.shop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Coupon;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.net.Webhook;
import com.stripe.param.CouponCreateParams;
import com.stripe.param.checkout.SessionCreateParams;
import com.techmarket.shop.config.AppProperties;
import com.techmarket.shop.domain.Order;
import com.techmarket.shop.domain.OrderItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

/**
 * Stripe Checkout (hosted page): card numbers are typed on stripe.com and never touch this server.
 * Only TEST keys are accepted; the app refuses to start with a live key.
 */
@Component
public class StripePaymentGateway implements PaymentGateway {
    private static final Logger log = LoggerFactory.getLogger(StripePaymentGateway.class);
    private static final Set<String> SESSION_EVENTS = Set.of(
            "checkout.session.completed", "checkout.session.async_payment_succeeded",
            "checkout.session.async_payment_failed", "checkout.session.expired");

    private final AppProperties props;
    private final ObjectMapper mapper;
    private final String secretKey;
    private final RequestOptions options;

    public StripePaymentGateway(AppProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
        String key = props.stripe().secretKey();
        if (key == null || key.isBlank()) {
            this.secretKey = null;
            this.options = null;
            log.info("Stripe is not configured (STRIPE_SECRET_KEY empty): card payments disabled, COD still works");
            return;
        }
        requireTestKey(key);
        this.secretKey = key.trim();
        this.options = RequestOptions.builder().setApiKey(this.secretKey).build();
        log.info("Stripe enabled in TEST mode");
    }

    /** Package-visible so a unit test can prove live keys are refused. */
    static void requireTestKey(String key) {
        String k = key.trim();
        if (!(k.startsWith("sk_test_") || k.startsWith("rk_test_"))) {
            throw new IllegalStateException(
                    "STRIPE_SECRET_KEY must be a Stripe TEST key (sk_test_...). Live keys are refused by design.");
        }
    }

    @Override
    public boolean enabled() {
        return secretKey != null;
    }

    @Override
    public CheckoutSession createCheckoutSession(Order order, String successUrl, String cancelUrl) {
        requireEnabled();
        String currency = props.currency();
        try {
            SessionCreateParams.Builder b = SessionCreateParams.builder()
                    .setMode(SessionCreateParams.Mode.PAYMENT)
                    .setSuccessUrl(successUrl)
                    .setCancelUrl(cancelUrl)
                    .setClientReferenceId(order.getOrderNumber())
                    .putMetadata("orderNumber", order.getOrderNumber())
                    .setExpiresAt(Instant.now().plusSeconds(props.stripe().checkoutMinutes() * 60L).getEpochSecond());
            if (order.getShippingEmail() != null && !order.getShippingEmail().isBlank()) {
                b.setCustomerEmail(order.getShippingEmail());
            }

            for (OrderItem item : order.getItems()) {
                SessionCreateParams.LineItem.PriceData.ProductData.Builder product =
                        SessionCreateParams.LineItem.PriceData.ProductData.builder().setName(item.getProductName());
                if (item.getProductImage() != null && item.getProductImage().startsWith("https://")) {
                    product.addImage(item.getProductImage());
                }
                b.addLineItem(lineItem(currency, cents(item.getPrice()), item.getQuantity(), product.build()));
            }
            if (order.getShippingCost().signum() > 0) {
                b.addLineItem(lineItem(currency, cents(order.getShippingCost()), 1, named("Shipping (" + order.getShippingMethod() + ")")));
            }
            if (order.getTax().signum() > 0) {
                b.addLineItem(lineItem(currency, cents(order.getTax()), 1, named("Tax")));
            }
            if (order.getDiscount().signum() > 0) {
                Coupon coupon = Coupon.create(CouponCreateParams.builder()
                        .setAmountOff(cents(order.getDiscount()))
                        .setCurrency(currency)
                        .setDuration(CouponCreateParams.Duration.ONCE)
                        .setName(order.getPromoCode() == null ? "Discount" : order.getPromoCode())
                        .build(), options);
                b.addDiscount(SessionCreateParams.Discount.builder().setCoupon(coupon.getId()).build());
            }

            Session session = Session.create(b.build(), options);
            return new CheckoutSession(session.getId(), session.getUrl());
        } catch (StripeException e) {
            log.error("Stripe checkout session failed: {}", e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not start the card payment. Please try again.");
        }
    }

    @Override
    public SessionState retrieveSession(String sessionId) {
        requireEnabled();
        try {
            Session s = Session.retrieve(sessionId, options);
            return new SessionState(s.getId(), s.getStatus(), s.getPaymentStatus(), s.getPaymentIntent());
        } catch (StripeException e) {
            log.warn("Stripe retrieve failed for {}: {}", sessionId, e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not check the payment status. Please try again.");
        }
    }

    @Override
    public void expireSession(String sessionId) {
        if (!enabled()) return;
        try {
            Session.retrieve(sessionId, options).expire(options);
        } catch (StripeException e) {
            log.info("Stripe session {} could not be expired (probably already closed): {}", sessionId, e.getMessage());
        }
    }

    @Override
    public WebhookEvent verifyWebhook(String payload, String signatureHeader) {
        String secret = props.stripe().webhookSecret();
        if (secret == null || secret.isBlank()) {
            throw ApiException.badRequest("Webhook is not configured");
        }
        Event event;
        try {
            event = Webhook.constructEvent(payload, signatureHeader, secret);
        } catch (SignatureVerificationException e) {
            throw ApiException.badRequest("Invalid webhook signature");
        }
        if (!SESSION_EVENTS.contains(event.getType())) {
            return new WebhookEvent(event.getType(), null);
        }
        // Read only the session id from the raw JSON; the authoritative state is fetched from Stripe afterwards.
        try {
            JsonNode id = mapper.readTree(event.getDataObjectDeserializer().getRawJson()).path("id");
            return new WebhookEvent(event.getType(), id.isTextual() ? id.asText() : null);
        } catch (Exception e) {
            throw ApiException.badRequest("Malformed webhook payload");
        }
    }

    private void requireEnabled() {
        if (!enabled()) {
            throw ApiException.badRequest("Card payments are not configured");
        }
    }

    private static long cents(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }

    private SessionCreateParams.LineItem.PriceData.ProductData named(String name) {
        return SessionCreateParams.LineItem.PriceData.ProductData.builder().setName(name).build();
    }

    private SessionCreateParams.LineItem lineItem(String currency, long unitAmount, long quantity,
                                                  SessionCreateParams.LineItem.PriceData.ProductData product) {
        return SessionCreateParams.LineItem.builder()
                .setQuantity(quantity)
                .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                        .setCurrency(currency)
                        .setUnitAmount(unitAmount)
                        .setProductData(product)
                        .build())
                .build();
    }
}
