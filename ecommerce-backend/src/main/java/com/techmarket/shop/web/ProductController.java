package com.techmarket.shop.web;

import com.techmarket.shop.dto.*;
import com.techmarket.shop.security.AuthUser;
import com.techmarket.shop.service.ProductQuery;
import com.techmarket.shop.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService products;

    public ProductController(ProductService products) {
        this.products = products;
    }

    @GetMapping
    ProductPageResponse list(@RequestParam(required = false) String keyword,
                             @RequestParam(required = false) Long category,
                             @RequestParam(required = false) BigDecimal minPrice,
                             @RequestParam(required = false) BigDecimal maxPrice,
                             @RequestParam(required = false) BigDecimal rating,
                             @RequestParam(required = false) String sort,
                             @RequestParam(required = false) Integer page,
                             @RequestParam(required = false) Integer limit) {
        return products.list(ProductQuery.of(keyword, category, minPrice, maxPrice, rating, sort, page, limit));
    }

    @GetMapping("/{id}")
    ProductDetailResponse get(@PathVariable Long id) {
        return products.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> create(@Valid @RequestBody ProductRequest req) {
        return Map.of("message", "Product created", "productId", products.create(req));
    }

    @PutMapping("/{id}")
    MessageResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        products.update(id, req);
        return new MessageResponse("Product updated");
    }

    @DeleteMapping("/{id}")
    MessageResponse delete(@PathVariable Long id) {
        products.delete(id);
        return new MessageResponse("Product removed");
    }

    @PostMapping("/{id}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    MessageResponse review(@PathVariable Long id, @Valid @RequestBody ReviewRequest req,
                           @AuthenticationPrincipal AuthUser principal) {
        products.addReview(id, req, principal);
        return new MessageResponse("Review added");
    }
}
