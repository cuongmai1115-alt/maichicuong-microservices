package com.example.productservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record IdReferenceRequest(
        @NotNull(message = "Mã tham chiếu không được để trống")
        @Positive(message = "Mã tham chiếu phải lớn hơn 0")
        Long id
) {}
