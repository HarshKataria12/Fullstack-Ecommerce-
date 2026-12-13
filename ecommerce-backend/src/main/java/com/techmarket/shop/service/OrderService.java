package com.techmarket.shop.service;

import com.techmarket.shop.config.AppProperties;
import com.techmarket.shop.domain.*;
import com.techmarket.shop.dto.*;
import com.techmarket.shop.repo.OrderRepository;
import com.techmarket.shop.repo.ProductRepository;
import com.techmarket.shop.repo.UserRepository;
import com.techmarket.shop.security.AuthUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;

@Service
public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OrderRepository orders;
    private final ProductRepository products;
    private final UserRepository users;
    private final CartService cart;
    private final PricingService pricing;
    private final PaymentGateway gateway;
    private final CatalogCache cache;
    private final AppProperties props;

    public OrderService(OrderRepository orders, ProductRepository products, UserRepository users, CartService cart,
                        PricingService pricing, PaymentGateway gateway, CatalogCache cache, AppProperties props) {
        this.orders = orders;
        this.products = products;
        this.users = users;
        this.cart = cart;
        this.pricing = pricing;
        this.gateway = gateway;
        this.cache = cache;
        this.props = props;
    }

    /**
     * Builds the order from the server-side cart, reserves stock atomically and, for card payments, opens a
     * Stripe Checkout session. Everything is one transaction: if Stripe fails, stock and order roll back.
     */
    @Transactional
    public CheckoutResponse place(AuthUser principal, CartOwner cartOwner, CreateOrderRequest req) {
        List<CartService.Line> lines = cart.lines(cartOwner);
        if (lines.isEmpty()) {
            throw ApiException.badRequest("Your cart is empty");
        }
        if (req.paymentMethod() == PaymentMethod.STRIPE && !gateway.enabled()) {
            throw ApiException.badRequest("Card payments are not available right now");
        }

        BigDecimal subtotal = lines.stream()
                .map(l -> l.product().getPrice().multiply(BigDecimal.valueOf(l.qty())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        ShippingAddressDto a = req.shippingAddress();
        PricingService.Quote quote = pricing.quote(subtotal, a.shippingMethod(), req.promoCode());

        Order order = new Order();
        order.setOrderNumber(newOrderNumber());
        if (principal != null) {
            order.setUser(users.getReferenceById(principal.id()));
        }
        order.setSubtotal(quote.subtotal());
        order.setShippingCost(quote.shippingCost());
        order.setDiscount(quote.discount());
        order.setTax(quote.tax());
        order.setTotal(quote.total());
        order.setPromoCode(quote.promoCode());
        order.setShippingFirstName(a.firstName());
        order.setShippingLastName(a.lastName());
        order.setShippingEmail(a.email());
        order.setShippingPhone(a.phone());
        order.setShippingAddress(a.shippingAddressLine());
        order.setShippingCity(a.shippingCity());
        order.setShippingState(a.shippingState());
        order.setShippingPostalCode(a.shippingPostalCode());
        order.setShippingCountry(a.shippingCountry());
        order.setShippingMethod(a.shippingMethod() == null || a.shippingMethod().isBlank() ? "Standard" : a.shippingMethod());
        order.setPaymentMethod(req.paymentMethod());
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setCartKey(cartOwner.key());

        for (CartService.Line line : lines) {
            Product p = line.product();
            if (products.decrementStock(p.getId(), line.qty()) == 0) {
                throw ApiException.conflict("Not enough stock for " + p.getName());
            }
            OrderItem item = new OrderItem();
            item.setProductId(p.getId());
            item.setProductName(p.getName());
            item.setProductImage(p.getImageUrl());
            item.setPrice(p.getPrice());
            item.setQuantity(line.qty());
            order.addItem(item);
        }

        String checkoutUrl = null;
        if (req.paymentMethod() == PaymentMethod.STRIPE) {
            String base = props.frontendUrl();
            var session = gateway.createCheckoutSession(order,
                    base + "/order-confirmation?session_id={CHECKOUT_SESSION_ID}",
                    base + "/payment?canceled=1&session_id={CHECKOUT_SESSION_ID}");
            order.setStripeSessionId(session.id());
            checkoutUrl = session.url();
        }
        orders.save(order);

        if (req.paymentMethod() == PaymentMethod.COD) {
            cart.clear(cartOwner);
        }
        cache.evictProducts();
        return new CheckoutResponse(OrderResponse.from(order), checkoutUrl);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> myOrders(Long userId) {
        return orders.findByUserIdOrderByCreatedAtDesc(userId).stream().map(OrderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id, AuthUser principal) {
        Order o = orders.findWithUserById(id).orElseThrow(() -> ApiException.notFound("Order not found"));
        boolean owner = o.getUser() != null && o.getUser().getId().equals(principal.id());
        if (!principal.isAdmin() && !owner) {
            throw ApiException.forbidden("Not authorized");
        }
        return OrderResponse.from(o);
    }

    @Transactional(readOnly = true)
    public OrderPageResponse listAll(OrderStatus status, int page, int limit) {
        PageRequest pageable = PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(limit, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        Page<Order> result = status == null ? orders.findAllBy(pageable) : orders.findByStatus(status, pageable);
        return new OrderPageResponse(result.getContent().stream().map(OrderResponse::from).toList(),
                result.getTotalElements(), Math.max(page, 1));
    }

    @Transactional
    public void updateStatus(Long id, OrderStatus newStatus) {
        Order o = orders.findById(id).orElseThrow(() -> ApiException.notFound("Order not found"));
        if (o.getStatus() == OrderStatus.CANCELLED && newStatus != OrderStatus.CANCELLED) {
            throw ApiException.badRequest("A cancelled order cannot be reopened");
        }
        if (o.getStatus() != OrderStatus.CANCELLED && newStatus == OrderStatus.CANCELLED) {
            restock(o); // only on the transition, so repeated PUTs never double-restock
        }
        o.setStatus(newStatus);
        if (newStatus == OrderStatus.DELIVERED && o.getPaymentMethod() == PaymentMethod.COD
                && o.getPaymentStatus() == PaymentStatus.PENDING) {
            o.setPaymentStatus(PaymentStatus.PAID); // cash is collected on delivery
        }
        orders.save(o);
    }

    @Transactional(readOnly = true)
    public DashboardResponse stats() {
        return new DashboardResponse(
                orders.sumTotalExcluding(OrderStatus.CANCELLED),
                orders.count(), users.count(), products.count(),
                orders.findTop5ByOrderByCreatedAtDesc().stream().map(OrderResponse::from).toList(),
                orders.countByStatus(),
                orders.monthlySales().stream()
                        .map(m -> new DashboardResponse.MonthlySalesResponse(m.getMonth(), m.getRevenue(), m.getOrders()))
                        .toList(),
                orders.topProducts(PageRequest.of(0, 5)));
    }

    // ---- payment settlement (called by PaymentService, inside its transaction) ------------------

    public void markPaid(Order order, String paymentIntentId) {
        if (order.getPaymentStatus() == PaymentStatus.PAID) return; // idempotent
        if (order.getPaymentStatus() != PaymentStatus.PENDING) {
            log.error("Order {} was paid on Stripe after being {}; refund it from the Stripe dashboard",
                    order.getOrderNumber(), order.getPaymentStatus());
            return;
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setStripePaymentIntent(paymentIntentId);
        orders.save(order);
        cart.deleteKey(order.getCartKey());
    }

    public void markPaymentFailed(Order order) {
        if (order.getPaymentStatus() != PaymentStatus.PENDING) return;
        order.setPaymentStatus(PaymentStatus.FAILED);
        if (order.getStatus() != OrderStatus.CANCELLED) {
            restock(order);
            order.setStatus(OrderStatus.CANCELLED);
        }
        orders.save(order);
    }

    private void restock(Order order) {
        for (OrderItem item : order.getItems()) {
            if (item.getProductId() != null) {
                products.incrementStock(item.getProductId(), item.getQuantity());
            }
        }
        cache.evictProducts();
    }

    static String newOrderNumber() {
        StringBuilder sb = new StringBuilder("ORD-").append(Long.toString(System.currentTimeMillis(), 36).toUpperCase());
        for (int i = 0; i < 4; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
