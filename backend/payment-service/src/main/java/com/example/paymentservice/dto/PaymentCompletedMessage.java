package com.example.paymentservice.dto;

import java.math.BigDecimal;

public record PaymentCompletedMessage(
        Long orderId,
        Long paymentId,
        String transactionCode,
        BigDecimal amount,
        String method,
        String status
) {}
