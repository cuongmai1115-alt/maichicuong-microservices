package com.example.productservice.dto;

import java.util.List;

// Câu E: Message nhận từ Order Service khi huỷ đơn
public record OrderCancelledMessage(
        Long orderId,
        List<Item> items
) {
    public record Item(
            Long productId,
            Integer quantity
    ) {}
}
