package com.techmarket.shop.dto;

import java.io.Serializable;
import java.util.List;

public record ProductPageResponse(List<ProductResponse> products, int page, int pages, long total)
        implements Serializable {
}
