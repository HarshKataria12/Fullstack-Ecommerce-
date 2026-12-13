package com.techmarket.shop.web;

import com.techmarket.shop.dto.CategoryRequest;
import com.techmarket.shop.dto.CategoryResponse;
import com.techmarket.shop.dto.MessageResponse;
import com.techmarket.shop.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final CategoryService categories;

    public CategoryController(CategoryService categories) {
        this.categories = categories;
    }

    @GetMapping
    List<CategoryResponse> list() {
        return categories.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> create(@Valid @RequestBody CategoryRequest req) {
        return Map.of("message", "Category created", "categoryId", categories.create(req));
    }

    @PutMapping("/{id}")
    MessageResponse update(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        categories.update(id, req);
        return new MessageResponse("Category updated");
    }

    @DeleteMapping("/{id}")
    MessageResponse delete(@PathVariable Long id) {
        categories.delete(id);
        return new MessageResponse("Category removed");
    }
}
