package com.example.paymentservice.dto;

import java.math.BigDecimal;

public record OrderSummaryResponse(
        Long id,
        String status,
        String paymentStatus,
        BigDecimal totalAmount
) {}
