package com.example.inventoryservice.dto;

import com.example.inventoryservice.entity.InventoryTransactionType;
import java.time.LocalDateTime;

public record InventoryTransactionResponse(
        Long id,
        Long productId,
        Long orderId,
        InventoryTransactionType type,
        Integer quantity,
        String note,
        LocalDateTime createdAt
) {}
