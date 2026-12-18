package com.example.paymentservice.dto;

import com.example.paymentservice.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Chỉ cho đổi phương thức và ghi chú khi giao dịch còn chờ thanh toán
public record PaymentUpdateRequest(
        @NotNull(message = "Phương thức thanh toán không được để trống (COD hoặc BANK_TRANSFER)")
        PaymentMethod method,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note
) {}
