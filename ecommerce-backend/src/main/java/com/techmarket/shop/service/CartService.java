package com.techmarket.shop.service;

import com.techmarket.shop.config.AppProperties;
import com.techmarket.shop.domain.Product;
import com.techmarket.shop.dto.CartItemResponse;
import com.techmarket.shop.dto.CartResponse;
import com.techmarket.shop.repo.ProductRepository;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;

/**
 * Carts live in Redis, one hash per owner (productId -> quantity) with a sliding TTL. Prices, names and
 * stock are always read from PostgreSQL, so a cart can never carry a stale or tampered price.
 */
@Service
public class CartService {
    private final StringRedisTemplate redis;
    private final ProductRepository products;
    private final AppProperties props;

    public CartService(StringRedisTemplate redis, ProductRepository products, AppProperties props) {
        this.redis = redis;
        this.products = products;
        this.props = props;
    }

    public CartResponse get(CartOwner owner) {
        return build(entries(owner));
    }

    /** A priced snapshot used by checkout; empty carts are rejected by the caller. */
    public List<Line> lines(CartOwner owner) {
        Map<Long, Integer> qtys = entries(owner);
        if (qtys.isEmpty()) return List.of();
        Map<Long, Product> byId = new HashMap<>();
        products.findAllById(qtys.keySet()).forEach(p -> byId.put(p.getId(), p));
        List<Line> lines = new ArrayList<>();
        qtys.forEach((id, qty) -> {
            Product p = byId.get(id);
            if (p != null) lines.add(new Line(p, qty));
        });
        lines.sort(Comparator.comparing(l -> l.product().getId()));
        return lines;
    }

    public CartResponse add(CartOwner owner, Long productId, int qty) {
        Product p = requireProduct(productId);
        int next = current(owner, productId) + qty;
        assertInStock(p, next);
        write(owner, productId, next);
        return get(owner);
    }

    public CartResponse setQuantity(CartOwner owner, Long productId, int qty) {
        Product p = requireProduct(productId);
        assertInStock(p, qty);
        write(owner, productId, qty);
        return get(owner);
    }

    public CartResponse remove(CartOwner owner, Long productId) {
        hash().delete(owner.key(), String.valueOf(productId));
        return get(owner);
    }

    public CartResponse clear(CartOwner owner) {
        redis.delete(owner.key());
        return new CartResponse(List.of(), BigDecimal.ZERO.setScale(2), 0);
    }

    public void deleteKey(String key) {
        if (key != null) redis.delete(key);
    }

    /** Folds an anonymous cart into the user's cart after login, capping each line at available stock. */
    public CartResponse merge(CartOwner guest, CartOwner user) {
        Map<Long, Integer> guestItems = entries(guest);
        if (!guestItems.isEmpty()) {
            Map<Long, Product> byId = new HashMap<>();
            products.findAllById(guestItems.keySet()).forEach(p -> byId.put(p.getId(), p));
            guestItems.forEach((id, qty) -> {
                Product p = byId.get(id);
                if (p == null || p.getStockQuantity() < 1) return;
                int merged = Math.min(current(user, id) + qty, Math.min(p.getStockQuantity(), 99));
                write(user, id, merged);
            });
            redis.delete(guest.key());
        }
        return get(user);
    }

    public record Line(Product product, int qty) {
    }

    // ---- internals -------------------------------------------------------------------------

    private CartResponse build(Map<Long, Integer> qtys) {
        if (qtys.isEmpty()) return new CartResponse(List.of(), BigDecimal.ZERO.setScale(2), 0);
        Map<Long, Product> byId = new HashMap<>();
        products.findAllById(qtys.keySet()).forEach(p -> byId.put(p.getId(), p));
        List<CartItemResponse> items = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int count = 0;
        for (Map.Entry<Long, Integer> e : new TreeMap<>(qtys).entrySet()) {
            Product p = byId.get(e.getKey());
            if (p == null) continue; // product was deleted after being added
            items.add(new CartItemResponse(p.getId(), p.getName(), p.getPrice(), p.getImageUrl(),
                    p.getStockQuantity(), e.getValue()));
            subtotal = subtotal.add(p.getPrice().multiply(BigDecimal.valueOf(e.getValue())));
            count += e.getValue();
        }
        return new CartResponse(items, subtotal.setScale(2), count);
    }

    private Map<Long, Integer> entries(CartOwner owner) {
        Map<Object, Object> raw = hash().entries(owner.key());
        Map<Long, Integer> out = new HashMap<>();
        raw.forEach((k, v) -> {
            try {
                int qty = Integer.parseInt(String.valueOf(v));
                if (qty > 0) out.put(Long.parseLong(String.valueOf(k)), qty);
            } catch (NumberFormatException ignored) {
                // ignore corrupt entries
            }
        });
        return out;
    }

    private int current(CartOwner owner, Long productId) {
        Object v = hash().get(owner.key(), String.valueOf(productId));
        return v == null ? 0 : Integer.parseInt(String.valueOf(v));
    }

    private void write(CartOwner owner, Long productId, int qty) {
        hash().put(owner.key(), String.valueOf(productId), String.valueOf(qty));
        int days = owner.guest() ? props.cart().guestTtlDays() : props.cart().userTtlDays();
        redis.expire(owner.key(), Duration.ofDays(days));
    }

    private Product requireProduct(Long id) {
        return products.findById(id).orElseThrow(() -> ApiException.notFound("Product not found"));
    }

    private static void assertInStock(Product p, int qty) {
        if (qty > p.getStockQuantity()) {
            throw ApiException.conflict(p.getStockQuantity() == 0
                    ? p.getName() + " is out of stock"
                    : "Only " + p.getStockQuantity() + " of " + p.getName() + " left in stock");
        }
    }

    private HashOperations<String, Object, Object> hash() {
        return redis.opsForHash();
    }
}
