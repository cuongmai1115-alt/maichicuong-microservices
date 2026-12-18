package com.example.orderservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CartRequest(
        @NotNull(message = "Mã khách hàng không được để trống")
        @Positive(message = "Mã khách hàng phải lớn hơn 0")
        Long customerId
) {}
