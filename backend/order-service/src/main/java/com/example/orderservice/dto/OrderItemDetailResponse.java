package com.example.orderservice.dto;

import java.math.BigDecimal;

public record OrderItemDetailResponse(
        Long id,
        Long orderId,
        Long productId,
        String productName,
        Integer quantity,
        BigDecimal unitPrice
) {}
