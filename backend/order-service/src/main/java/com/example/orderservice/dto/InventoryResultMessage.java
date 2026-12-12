package com.example.orderservice.dto;

// Câu E: kết quả xử lý tồn kho do Product Service gửi về
public record InventoryResultMessage(
        Long orderId,
        boolean success,
        String reason
) {}
