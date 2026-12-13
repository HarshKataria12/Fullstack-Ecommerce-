package com.techmarket.shop.service;

import com.techmarket.shop.config.CacheConfig;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Programmatic eviction used by every service that changes products, stock or categories.
 * Inside a transaction the eviction runs after commit, so a concurrent reader cannot re-cache pre-commit data.
 */
@Component
public class CatalogCache {
    private final CacheManager cacheManager;

    public CatalogCache(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    public void evictProducts() {
        afterCommit(() -> {
            clear(CacheConfig.PRODUCT);
            clear(CacheConfig.PRODUCT_PAGE);
        });
    }

    public void evictAll() {
        afterCommit(() -> {
            clear(CacheConfig.PRODUCT);
            clear(CacheConfig.PRODUCT_PAGE);
            clear(CacheConfig.CATEGORIES);
        });
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private void clear(String name) {
        Cache cache = cacheManager.getCache(name);
        if (cache != null) {
            try {
                cache.clear();
            } catch (RuntimeException ignored) {
                // Redis down: entries expire on their own TTL.
            }
        }
    }
}
