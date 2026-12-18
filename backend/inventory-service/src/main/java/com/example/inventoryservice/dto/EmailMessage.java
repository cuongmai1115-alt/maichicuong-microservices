package com.example.inventoryservice.dto;

public record EmailMessage(
        Long orderId,
        String customerName,
        String email,
        String subject,
        String body
) {}
