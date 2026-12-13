package com.techmarket.shop.service;

import com.techmarket.shop.config.CacheConfig;
import com.techmarket.shop.domain.Category;
import com.techmarket.shop.domain.Product;
import com.techmarket.shop.domain.Review;
import com.techmarket.shop.dto.*;
import com.techmarket.shop.repo.CategoryRepository;
import com.techmarket.shop.repo.ProductRepository;
import com.techmarket.shop.repo.ReviewRepository;
import com.techmarket.shop.repo.UserRepository;
import com.techmarket.shop.security.AuthUser;
import jakarta.persistence.criteria.Predicate;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final ReviewRepository reviews;
    private final UserRepository users;
    private final CatalogCache cache;

    public ProductService(ProductRepository products, CategoryRepository categories, ReviewRepository reviews,
                          UserRepository users, CatalogCache cache) {
        this.products = products;
        this.categories = categories;
        this.reviews = reviews;
        this.users = users;
        this.cache = cache;
    }

    @Cacheable(value = CacheConfig.PRODUCT_PAGE, key = "#q.toString()")
    @Transactional(readOnly = true)
    public ProductPageResponse list(ProductQuery q) {
        PageRequest pageable = PageRequest.of(q.page() - 1, q.limit(), sortFor(q.sort()));
        Page<Product> page = products.findAll(specFor(q), pageable);
        List<ProductResponse> items = new ArrayList<>(page.getContent().stream().map(ProductResponse::from).toList());
        return new ProductPageResponse(items, q.page(), page.getTotalPages(), page.getTotalElements());
    }

    @Cacheable(value = CacheConfig.PRODUCT, key = "#id")
    @Transactional(readOnly = true)
    public ProductDetailResponse get(Long id) {
        Product p = products.findWithCategoryById(id).orElseThrow(() -> ApiException.notFound("Product not found"));
        List<ReviewResponse> rs = new ArrayList<>(reviews.findByProductIdWithUser(id).stream()
                .map(r -> new ReviewResponse(r.getId(), r.getRating(), r.getComment(), r.getCreatedAt(),
                        r.getUser().getId(), r.getUser().getName()))
                .toList());
        return ProductDetailResponse.from(p, rs);
    }

    @Transactional
    public Long create(ProductRequest req) {
        Product p = new Product();
        apply(p, req);
        products.save(p);
        cache.evictAll();
        return p.getId();
    }

    @Transactional
    public void update(Long id, ProductRequest req) {
        Product p = products.findById(id).orElseThrow(() -> ApiException.notFound("Product not found"));
        apply(p, req);
        products.save(p);
        cache.evictAll();
    }

    @Transactional
    public void delete(Long id) {
        Product p = products.findById(id).orElseThrow(() -> ApiException.notFound("Product not found"));
        products.delete(p);
        cache.evictAll();
    }

    @Transactional
    public void addReview(Long productId, ReviewRequest req, AuthUser principal) {
        Product product = products.findById(productId).orElseThrow(() -> ApiException.notFound("Product not found"));
        if (reviews.existsByProductIdAndUserId(productId, principal.id())) {
            throw ApiException.badRequest("You already reviewed this product");
        }
        Review review = new Review();
        review.setProduct(product);
        review.setUser(users.getReferenceById(principal.id()));
        review.setRating(req.rating());
        review.setComment(req.comment());
        reviews.saveAndFlush(review);

        ReviewRepository.RatingSummary summary = reviews.summarize(productId);
        product.setRating(BigDecimal.valueOf(summary.getAverage()).setScale(1, RoundingMode.HALF_UP));
        product.setNumReviews(summary.getTotal().intValue());
        products.save(product);
        cache.evictProducts();
    }

    private void apply(Product p, ProductRequest req) {
        p.setName(req.name().trim());
        p.setDescription(req.description());
        p.setPrice(req.price().setScale(2, RoundingMode.HALF_UP));
        p.setStockQuantity(req.stockQuantity());
        p.setImageUrl(req.imageUrl());
        if (req.categoryId() == null) {
            p.setCategory(null);
        } else {
            Category c = categories.findById(req.categoryId())
                    .orElseThrow(() -> ApiException.badRequest("Category does not exist"));
            p.setCategory(c);
        }
    }

    private static Sort sortFor(String sort) {
        return switch (sort) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price", "id");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price", "id");
            case "rating" -> Sort.by(Sort.Direction.DESC, "rating", "id");
            case "name" -> Sort.by(Sort.Direction.ASC, "name", "id");
            default -> Sort.by(Sort.Direction.DESC, "createdAt", "id");
        };
    }

    private static Specification<Product> specFor(ProductQuery q) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (q.keyword() != null) {
                String like = "%" + q.keyword().toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like, '\\'),
                        cb.like(cb.lower(root.get("description")), like, '\\')));
            }
            if (q.category() != null) ps.add(cb.equal(root.get("category").get("id"), q.category()));
            if (q.minPrice() != null) ps.add(cb.greaterThanOrEqualTo(root.get("price"), q.minPrice()));
            if (q.maxPrice() != null) ps.add(cb.lessThanOrEqualTo(root.get("price"), q.maxPrice()));
            if (q.rating() != null) ps.add(cb.greaterThanOrEqualTo(root.get("rating"), q.rating()));
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}
