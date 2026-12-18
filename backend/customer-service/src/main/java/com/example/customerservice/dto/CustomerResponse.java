package com.example.customerservice.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CustomerResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        Boolean active,
        LocalDateTime createdAt,
        List<AddressResponse> addresses
) {}
