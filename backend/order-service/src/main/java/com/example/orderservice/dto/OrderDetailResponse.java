package com.example.orderservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderDetailResponse(
        Long id,
        Long customerId,
        String customerName,
        String customerPhone,
        String shippingAddress,
        BigDecimal totalAmount,
        String status,
        String paymentStatus,
        LocalDateTime createdAt,
        List<OrderItemResponse> items
) {}
