package com.example.orderservice.dto;

import java.util.List;

// Câu D: Message gửi từ Order Service đến Product Service khi tạo đơn hàng
public record OrderCreatedMessage(
        Long orderId,
        List<Item> items
) {
    public record Item(
            Long productId,
            Integer quantity
    ) {}
}
