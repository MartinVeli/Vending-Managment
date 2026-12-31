package com.tu.vendingmanagement.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        BigDecimal price,
        List<CategoryResponse> categories
) {
    public record CategoryResponse(Long id, String name) {
    }
}
