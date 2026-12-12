package com.example.orderservice.dto;

import java.util.List;

// Câu E: Message gửi đến Product Service khi huỷ đơn để cộng lại tồn kho
public record OrderCancelledMessage(
        Long orderId,
        List<Item> items
) {
    public record Item(
            Long productId,
            Integer quantity
    ) {}
}
