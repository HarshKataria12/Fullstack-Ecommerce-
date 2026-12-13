package com.techmarket.shop.web;

import com.techmarket.shop.dto.MessageResponse;
import com.techmarket.shop.dto.OrderResponse;
import com.techmarket.shop.dto.PaymentConfigResponse;
import com.techmarket.shop.service.PaymentService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService payments;

    public PaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @GetMapping("/config")
    PaymentConfigResponse config() {
        return payments.config();
    }

    /** Stripe sends the customer here (via the frontend) after paying; the session id is unguessable. */
    @GetMapping("/confirm")
    OrderResponse confirm(@RequestParam("session_id") String sessionId) {
        return payments.confirm(sessionId);
    }

    @PostMapping("/cancel")
    MessageResponse cancel(@RequestParam("session_id") String sessionId) {
        return payments.cancel(sessionId);
    }

    /** Stripe -> server. The raw body is required to verify the signature. */
    @PostMapping("/webhook")
    MessageResponse webhook(@RequestBody String payload, @RequestHeader("Stripe-Signature") String signature) {
        payments.handleWebhook(payload, signature);
        return new MessageResponse("ok");
    }
}
