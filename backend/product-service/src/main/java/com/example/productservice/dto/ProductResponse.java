package com.example.productservice.dto;

import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        BigDecimal price,
        Integer quantity,
        CategoryResponse category,
        BrandResponse brand
) {}
