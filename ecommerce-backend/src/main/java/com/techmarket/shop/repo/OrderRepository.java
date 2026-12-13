package com.techmarket.shop.repo;

import com.techmarket.shop.domain.*;
import com.techmarket.shop.dto.StatusCount;
import com.techmarket.shop.dto.TopProduct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = "user")
    Optional<Order> findWithUserById(Long id);

    /** Row lock so a webhook and the browser return cannot both settle the same payment. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.stripeSessionId = :sessionId")
    Optional<Order> lockByStripeSessionId(@Param("sessionId") String sessionId);

    @EntityGraph(attributePaths = "user")
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = "user")
    Page<Order> findAllBy(Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    List<Order> findTop5ByOrderByCreatedAtDesc();

    List<Order> findByPaymentMethodAndPaymentStatusAndStatusNotAndCreatedAtBefore(
            PaymentMethod method, PaymentStatus paymentStatus, OrderStatus excluded, Instant before);

    @Query("select coalesce(sum(o.total), 0) from Order o where o.status <> :excluded")
    BigDecimal sumTotalExcluding(@Param("excluded") OrderStatus excluded);

    @Query("select new com.techmarket.shop.dto.StatusCount(o.status, count(o)) from Order o group by o.status")
    List<StatusCount> countByStatus();

    @Query(value = """
            select to_char(created_at, 'YYYY-MM') as month,
                   coalesce(sum(total), 0)        as revenue,
                   count(*)                       as orders
            from orders
            where status <> 'CANCELLED'
            group by 1
            order by 1 desc
            limit 12
            """, nativeQuery = true)
    List<MonthlySales> monthlySales();

    @Query("""
            select new com.techmarket.shop.dto.TopProduct(
                oi.productName, sum(oi.quantity), sum(oi.price * oi.quantity))
            from OrderItem oi join oi.order o
            where o.status <> com.techmarket.shop.domain.OrderStatus.CANCELLED
            group by oi.productName
            order by sum(oi.quantity) desc
            """)
    List<TopProduct> topProducts(Pageable pageable);

    interface MonthlySales {
        String getMonth();

        BigDecimal getRevenue();

        Long getOrders();
    }
}
