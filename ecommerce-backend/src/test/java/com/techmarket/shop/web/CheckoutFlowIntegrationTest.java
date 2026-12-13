package com.techmarket.shop.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.techmarket.shop.domain.Role;
import com.techmarket.shop.domain.User;
import com.techmarket.shop.repo.UserRepository;
import com.techmarket.shop.service.PaymentGateway;
import com.techmarket.shop.domain.Order;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end through the real HTTP layer, security, PostgreSQL and Redis; only Stripe is faked. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CheckoutFlowIntegrationTest {

    /** Stands in for Stripe: sessions start open/unpaid and a test "pays" them explicitly. */
    static class FakeGateway implements PaymentGateway {
        final Map<String, SessionState> sessions = new ConcurrentHashMap<>();

        public boolean enabled() {
            return true;
        }

        public CheckoutSession createCheckoutSession(Order order, String successUrl, String cancelUrl) {
            String id = "cs_test_" + order.getOrderNumber();
            sessions.put(id, new SessionState(id, "open", "unpaid", null));
            return new CheckoutSession(id, "https://checkout.stripe.test/" + id);
        }

        public SessionState retrieveSession(String id) {
            return sessions.get(id);
        }

        public void expireSession(String id) {
            sessions.computeIfPresent(id, (k, s) -> s.paid() ? s : new SessionState(k, "expired", "unpaid", null));
        }

        public WebhookEvent verifyWebhook(String payload, String signature) {
            if (!"valid".equals(signature)) throw com.techmarket.shop.service.ApiException.badRequest("Invalid webhook signature");
            return new WebhookEvent("checkout.session.completed", payload);
        }

        void pay(String id) {
            sessions.put(id, new SessionState(id, "complete", "paid", "pi_test_" + id));
        }
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        FakeGateway fakeGateway() {
            return new FakeGateway();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired Flyway flyway;
    @Autowired StringRedisTemplate redis;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired FakeGateway gateway;
    @Value("${spring.datasource.url}") String dbUrl;

    @BeforeEach
    void resetData() {
        // Hard stop: this wipes the schema, so it may only ever run against the dedicated test database.
        assertThat(dbUrl).endsWith("_test");
        flyway.clean();
        flyway.migrate();
        redis.getConnectionFactory().getConnection().serverCommands().flushDb();
        gateway.sessions.clear();
    }

    // ---- scenarios ------------------------------------------------------------------------------

    @Test
    void guestCodCheckoutReservesStockClearsCartAndIgnoresClientPrices() throws Exception {
        String cart = UUID.randomUUID().toString();
        addToCart(cart, null, 7, 2); // Sony WH-1000XM5 @ 349.99, stock 40

        JsonNode res = placeOrder(cart, null, "cod", """
                ,"clientTotal":0.01,"total":0.01""", 201);
        JsonNode order = res.get("order");
        assertThat(order.get("subtotal").decimalValue()).isEqualByComparingTo("699.98");
        assertThat(order.get("total").decimalValue()).isEqualByComparingTo("809.98"); // 699.98 + 5.00 shipping + 105.00 tax (104.997 rounded)
        assertThat(order.get("paymentStatus").asText()).isEqualTo("pending");
        assertThat(res.has("checkoutUrl")).isFalse();

        assertThat(stock(7)).isEqualTo(38);
        assertThat(get("/api/cart", cart, null, 200).get("items")).isEmpty();
    }

    @Test
    void cardCheckoutStaysPendingUntilStripeConfirmsThenClearsCart() throws Exception {
        String cart = UUID.randomUUID().toString();
        addToCart(cart, null, 8, 1);

        JsonNode res = placeOrder(cart, null, "stripe", "", 201);
        String checkoutUrl = res.get("checkoutUrl").asText();
        String sessionId = checkoutUrl.substring(checkoutUrl.lastIndexOf('/') + 1);
        assertThat(res.get("order").get("paymentStatus").asText()).isEqualTo("pending");
        assertThat(stock(8)).isEqualTo(49);
        assertThat(get("/api/cart", cart, null, 200).get("items")).hasSize(1); // kept until paid

        // customer returns but has not actually paid -> still pending
        assertThat(get("/api/payments/confirm?session_id=" + sessionId, null, null, 200).get("paymentStatus").asText())
                .isEqualTo("pending");

        gateway.pay(sessionId);
        assertThat(get("/api/payments/confirm?session_id=" + sessionId, null, null, 200).get("paymentStatus").asText())
                .isEqualTo("paid");
        assertThat(get("/api/cart", cart, null, 200).get("items")).isEmpty();
        assertThat(stock(8)).isEqualTo(49);

        // webhook for the same session is idempotent
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/payments/webhook").header("Stripe-Signature", "valid").content(sessionId))
                    .andExpect(status().isOk());
        }
        assertThat(get("/api/payments/confirm?session_id=" + sessionId, null, null, 200).get("paymentStatus").asText())
                .isEqualTo("paid");
    }

    @Test
    void cancellingCardPaymentRestocksAndKeepsTheCart() throws Exception {
        String cart = UUID.randomUUID().toString();
        addToCart(cart, null, 14, 3);
        JsonNode res = placeOrder(cart, null, "stripe", "", 201);
        String url = res.get("checkoutUrl").asText();
        String sessionId = url.substring(url.lastIndexOf('/') + 1);
        assertThat(stock(14)).isEqualTo(7);

        mvc.perform(post("/api/payments/cancel").param("session_id", sessionId)).andExpect(status().isOk());

        assertThat(stock(14)).isEqualTo(10);
        assertThat(get("/api/cart", cart, null, 200).get("items")).hasSize(1);
        JsonNode order = get("/api/payments/confirm?session_id=" + sessionId, null, null, 200);
        assertThat(order.get("paymentStatus").asText()).isEqualTo("failed");
        assertThat(order.get("status").asText()).isEqualTo("cancelled");
    }

    @Test
    void webhookWithBadSignatureIsRejected() throws Exception {
        mvc.perform(post("/api/payments/webhook").header("Stripe-Signature", "forged").content("cs_test_x"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyOneOfTwoCompetingOrdersGetsTheLastStock() throws Exception {
        String a = UUID.randomUUID().toString();
        String b = UUID.randomUUID().toString();
        addToCart(a, null, 14, 10); // PlayStation 5, stock 10
        addToCart(b, null, 14, 10);

        placeOrder(a, null, "cod", "", 201);
        JsonNode lost = placeOrder(b, null, "cod", "", 409);

        assertThat(lost.get("message").asText()).contains("Not enough stock");
        assertThat(stock(14)).isEqualTo(0);
        assertThat(get("/api/cart", b, null, 200).get("items")).hasSize(1); // loser keeps their cart
    }

    @Test
    void ordersAreProtectedByOwnerAndRole() throws Exception {
        String alice = register("alice@example.com");
        String bob = register("bob@example.com");
        String admin = adminToken();

        addToCart(null, alice, 10, 1);
        long orderId = placeOrder(null, alice, "cod", "", 201).get("order").get("id").asLong();

        get("/api/orders/" + orderId, null, alice, 200);
        get("/api/orders/" + orderId, null, admin, 200);
        get("/api/orders/" + orderId, null, bob, 403);
        get("/api/orders/" + orderId, null, null, 401);
        get("/api/orders/myorders", null, null, 401);
        assertThat(get("/api/orders/myorders", null, alice, 200)).hasSize(1);
        assertThat(get("/api/orders/myorders", null, bob, 200)).isEmpty();
        get("/api/orders/all", null, alice, 403);
        get("/api/orders/stats/dashboard", null, alice, 403);
        assertThat(get("/api/orders/all", null, admin, 200).get("total").asInt()).isEqualTo(1);
        get("/api/users", null, bob, 403);
    }

    @Test
    void guestCartMergesIntoUserCartOnLogin() throws Exception {
        String guest = UUID.randomUUID().toString();
        String token = register("carol@example.com");
        addToCart(null, token, 10, 1);
        addToCart(guest, null, 10, 2);
        addToCart(guest, null, 11, 1);

        MvcResult r = mvc.perform(post("/api/cart/merge").header("X-Cart-Id", guest)
                .header("Authorization", "Bearer " + token)).andExpect(status().isOk()).andReturn();
        JsonNode merged = json.readTree(r.getResponse().getContentAsString());
        assertThat(merged.get("itemCount").asInt()).isEqualTo(4);
        assertThat(get("/api/cart", guest, null, 200).get("items")).isEmpty();
    }

    @Test
    void cancellingAnOrderTwiceRestocksOnlyOnce() throws Exception {
        String cart = UUID.randomUUID().toString();
        addToCart(cart, null, 7, 4);
        long id = placeOrder(cart, null, "cod", "", 201).get("order").get("id").asLong();
        assertThat(stock(7)).isEqualTo(36);
        String admin = adminToken();

        for (int i = 0; i < 2; i++) {
            mvc.perform(put("/api/orders/" + id + "/status").header("Authorization", "Bearer " + admin)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"cancelled\"}")).andExpect(status().isOk());
        }
        assertThat(stock(7)).isEqualTo(40);
    }

    // ---- helpers -------------------------------------------------------------------------------

    private static final String ADDRESS = """
            "shippingAddress":{"firstName":"Ada","lastName":"Lovelace","email":"ada@example.com",
            "shippingAddressLine":"1 Main St","shippingCity":"Dublin","shippingCountry":"Ireland","shippingMethod":"Standard"}""";

    private JsonNode placeOrder(String cartId, String token, String method, String extraFields, int expected) throws Exception {
        String body = "{\"paymentMethod\":\"" + method + "\"," + ADDRESS + extraFields + "}";
        MockHttpServletRequestBuilder req = post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body);
        return perform(req, cartId, token, expected);
    }

    private void addToCart(String cartId, String token, long productId, int qty) throws Exception {
        perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":" + productId + ",\"qty\":" + qty + "}"), cartId, token, 200);
    }

    private JsonNode get(String url, String cartId, String token, int expected) throws Exception {
        return perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url), cartId, token, expected);
    }

    private JsonNode perform(MockHttpServletRequestBuilder req, String cartId, String token, int expected) throws Exception {
        if (cartId != null) req.header("X-Cart-Id", cartId);
        if (token != null) req.header("Authorization", "Bearer " + token);
        MvcResult r = mvc.perform(req).andExpect(status().is(expected)).andReturn();
        String body = r.getResponse().getContentAsString();
        return body.isBlank() ? json.nullNode() : json.readTree(body);
    }

    private int stock(long productId) throws Exception {
        return get("/api/products/" + productId, null, null, 200).get("stockQuantity").asInt();
    }

    private String register(String email) throws Exception {
        MvcResult r = mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test\",\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated()).andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    private String adminToken() throws Exception {
        User admin = new User();
        admin.setName("Admin");
        admin.setEmail("admin@test.example");
        admin.setPassword(encoder.encode("admin-pass-123"));
        admin.setRole(Role.ADMIN);
        users.save(admin);
        MvcResult r = mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@test.example\",\"password\":\"admin-pass-123\"}"))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }
}
