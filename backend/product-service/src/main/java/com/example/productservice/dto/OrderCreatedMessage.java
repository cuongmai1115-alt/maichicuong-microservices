package com.example.productservice.dto;

import java.util.List;

// Message nhận từ Order Service (cùng cấu trúc JSON với bên Order Service)
public record OrderCreatedMessage(
        Long orderId,
        List<Item> items
) {
    public record Item(
            Long productId,
            Integer quantity
    ) {}
}
