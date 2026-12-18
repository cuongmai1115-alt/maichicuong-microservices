package com.example.inventoryservice.dto;

public record InventoryResultMessage(
        Long orderId,
        boolean success,
        String reason,
        String operation
) {
    public InventoryResultMessage(Long orderId, boolean success, String reason) {
        this(orderId, success, reason, "RESERVE");
    }
}
