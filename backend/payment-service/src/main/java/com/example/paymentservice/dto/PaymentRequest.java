package com.example.paymentservice.dto;

import com.example.paymentservice.entity.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record PaymentRequest(
        @NotNull(message = "Mã đơn hàng không được để trống")
        @Positive(message = "Mã đơn hàng phải lớn hơn 0")
        Long orderId,

        @NotNull(message = "Số tiền không được để trống")
        @DecimalMin(value = "0.01", message = "Số tiền phải lớn hơn 0")
        @Digits(integer = 17, fraction = 2, message = "Số tiền tối đa 2 chữ số thập phân")
        BigDecimal amount,

        @NotNull(message = "Phương thức thanh toán không được để trống (COD hoặc BANK_TRANSFER)")
        PaymentMethod method,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note
) {}
