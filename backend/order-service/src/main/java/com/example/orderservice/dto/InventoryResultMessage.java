package com.example.orderservice.dto;

// Kết quả giữ hàng hoặc chốt xuất kho từ Inventory Service.
public record InventoryResultMessage(
        Long orderId,
        boolean success,
        String reason,
        String operation
) {}
