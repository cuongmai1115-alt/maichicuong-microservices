package com.example.orderservice.dto;

import java.util.List;

public record CustomerResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        Boolean active,
        List<AddressDto> addresses
) {
    public record AddressDto(
            Long id,
            Long customerId,
            String receiverName,
            String receiverPhone,
            String addressLine,
            Boolean isDefault
    ) {}
}
