package com.techmarket.shop.dto;

import java.io.Serializable;

public record CategoryResponse(Long id, String name, String description, String imageUrl, long productCount)
        implements Serializable {
}
