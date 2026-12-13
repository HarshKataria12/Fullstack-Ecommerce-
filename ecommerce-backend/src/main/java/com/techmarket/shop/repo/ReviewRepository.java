package com.techmarket.shop.repo;

import com.techmarket.shop.domain.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @Query("select r from Review r join fetch r.user where r.product.id = :productId order by r.createdAt desc")
    List<Review> findByProductIdWithUser(@Param("productId") Long productId);

    boolean existsByProductIdAndUserId(Long productId, Long userId);

    @Query("select avg(r.rating) as average, count(r) as total from Review r where r.product.id = :productId")
    RatingSummary summarize(@Param("productId") Long productId);

    interface RatingSummary {
        Double getAverage();

        Long getTotal();
    }
}
