package com.example.productservice.dto;

// Câu E: kết quả xử lý tồn kho gửi về Order Service
public record InventoryResultMessage(
        Long orderId,
        boolean success,
        String reason
) {}
