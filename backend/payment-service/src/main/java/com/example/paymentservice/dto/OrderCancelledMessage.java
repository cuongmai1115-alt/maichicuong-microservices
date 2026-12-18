package com.example.paymentservice.dto;

import java.util.List;

public record OrderCancelledMessage(
        Long orderId,
        List<Item> items
) {
    public record Item(Long productId, Integer quantity) {}
}
