package com.example.customerservice.dto;

public record AddressResponse(
        Long id,
        Long customerId,
        String receiverName,
        String receiverPhone,
        String addressLine,
        Boolean isDefault
) {}
