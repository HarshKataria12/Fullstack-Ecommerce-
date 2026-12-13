package com.techmarket.shop.service;

import com.techmarket.shop.config.AppProperties;
import com.techmarket.shop.domain.*;
import com.techmarket.shop.dto.MessageResponse;
import com.techmarket.shop.dto.OrderResponse;
import com.techmarket.shop.dto.PaymentConfigResponse;
import com.techmarket.shop.repo.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Settles Stripe payments. The browser return, the webhook and the periodic sweep all funnel into
 * {@link #settle}, which asks Stripe for the real state and is safe to run any number of times.
 */
@Service
public class PaymentService {
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentGateway gateway;
    private final OrderRepository orders;
    private final OrderService orderService;
    private final AppProperties props;

    public PaymentService(PaymentGateway gateway, OrderRepository orders, OrderService orderService, AppProperties props) {
        this.gateway = gateway;
        this.orders = orders;
        this.orderService = orderService;
        this.props = props;
    }

    public PaymentConfigResponse config() {
        return new PaymentConfigResponse(gateway.enabled(), true, true, props.currency());
    }

    /** Called when Stripe sends the customer back to the confirmation page. */
    @Transactional
    public OrderResponse confirm(String sessionId) {
        Order order = lock(sessionId);
        settle(order);
        return OrderResponse.from(order);
    }

    /** Called when the customer comes back from Stripe via the Cancel link. */
    @Transactional
    public MessageResponse cancel(String sessionId) {
        Order order = lock(sessionId);
        PaymentGateway.SessionState state = gateway.retrieveSession(sessionId);
        if (state.paid()) {
            orderService.markPaid(order, state.paymentIntentId());
            return new MessageResponse("Payment was already completed");
        }
        gateway.expireSession(sessionId);
        orderService.markPaymentFailed(order);
        return new MessageResponse("Payment cancelled. Your cart is still saved.");
    }

    @Transactional
    public void handleWebhook(String payload, String signature) {
        PaymentGateway.WebhookEvent event = gateway.verifyWebhook(payload, signature);
        if (event.sessionId() == null) return; // an event type we do not act on
        orders.lockByStripeSessionId(event.sessionId()).ifPresentOrElse(this::settle,
                () -> log.warn("Webhook {} for unknown session {}", event.type(), event.sessionId()));
    }

    /** Safety net for missed webhooks/returns: reconciles abandoned checkouts so stock is not held forever. */
    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT2M")
    @Transactional
    public void sweepAbandonedCheckouts() {
        if (!gateway.enabled()) return;
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(props.stripe().checkoutMinutes() + 5L));
        List<Order> stale = orders.findByPaymentMethodAndPaymentStatusAndStatusNotAndCreatedAtBefore(
                PaymentMethod.STRIPE, PaymentStatus.PENDING, OrderStatus.CANCELLED, cutoff);
        for (Order o : stale) {
            try {
                if (o.getStripeSessionId() != null) {
                    gateway.expireSession(o.getStripeSessionId());
                    settle(o);
                }
                if (o.getPaymentStatus() == PaymentStatus.PENDING) {
                    orderService.markPaymentFailed(o);
                }
            } catch (RuntimeException e) {
                log.warn("Could not reconcile order {}: {}", o.getOrderNumber(), e.getMessage());
            }
        }
    }

    private void settle(Order order) {
        if (order.getStripeSessionId() == null) return;
        PaymentGateway.SessionState state = gateway.retrieveSession(order.getStripeSessionId());
        if (state.paid()) {
            orderService.markPaid(order, state.paymentIntentId());
        } else if (state.expired()) {
            orderService.markPaymentFailed(order);
        }
    }

    private Order lock(String sessionId) {
        return orders.lockByStripeSessionId(sessionId).orElseThrow(() -> ApiException.notFound("Order not found"));
    }
}
