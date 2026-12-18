package com.example.productservice.dto;

public record ProductImageResponse(
        Long id,
        Long productId,
        String productName,
        String imageUrl
) {}
