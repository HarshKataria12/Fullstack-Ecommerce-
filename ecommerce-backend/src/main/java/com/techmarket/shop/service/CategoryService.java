package com.techmarket.shop.service;

import com.techmarket.shop.config.CacheConfig;
import com.techmarket.shop.domain.Category;
import com.techmarket.shop.dto.CategoryRequest;
import com.techmarket.shop.dto.CategoryResponse;
import com.techmarket.shop.repo.CategoryRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class CategoryService {
    private final CategoryRepository categories;
    private final CatalogCache cache;

    public CategoryService(CategoryRepository categories, CatalogCache cache) {
        this.categories = categories;
        this.cache = cache;
    }

    /** Returned as an ArrayList so the Redis cache can serialize it. */
    @Cacheable(CacheConfig.CATEGORIES)
    @Transactional(readOnly = true)
    public ArrayList<CategoryResponse> list() {
        List<CategoryResponse> all = categories.findAllWithProductCount();
        return new ArrayList<>(all);
    }

    @Transactional
    public Long create(CategoryRequest req) {
        if (categories.existsByNameIgnoreCase(req.name().trim())) {
            throw ApiException.badRequest("Category already exists");
        }
        Category c = new Category();
        apply(c, req);
        categories.save(c);
        cache.evictAll();
        return c.getId();
    }

    @Transactional
    public void update(Long id, CategoryRequest req) {
        Category c = categories.findById(id).orElseThrow(() -> ApiException.notFound("Category not found"));
        apply(c, req);
        categories.save(c);
        cache.evictAll();
    }

    @Transactional
    public void delete(Long id) {
        Category c = categories.findById(id).orElseThrow(() -> ApiException.notFound("Category not found"));
        categories.delete(c);
        cache.evictAll();
    }

    private void apply(Category c, CategoryRequest req) {
        c.setName(req.name().trim());
        c.setDescription(req.description());
        c.setImageUrl(req.imageUrl());
    }
}
