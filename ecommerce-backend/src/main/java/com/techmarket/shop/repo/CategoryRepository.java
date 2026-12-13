package com.techmarket.shop.repo;

import com.techmarket.shop.domain.Category;
import com.techmarket.shop.dto.CategoryResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    boolean existsByNameIgnoreCase(String name);

    @Query("""
            select new com.techmarket.shop.dto.CategoryResponse(
                c.id, c.name, c.description, c.imageUrl, count(p))
            from Category c left join Product p on p.category = c
            group by c.id, c.name, c.description, c.imageUrl
            order by c.name
            """)
    List<CategoryResponse> findAllWithProductCount();
}
