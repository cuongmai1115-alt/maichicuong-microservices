package com.example.orderservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record CartItemRequest(
        @NotNull(message = "Mã giỏ hàng không được để trống")
        @Positive(message = "Mã giỏ hàng phải lớn hơn 0")
        Long cartId,

        @NotNull(message = "Mã sản phẩm không được để trống")
        @Positive(message = "Mã sản phẩm phải lớn hơn 0")
        Long productId,

        @NotNull(message = "Số lượng không được để trống")
        @Positive(message = "Số lượng phải lớn hơn 0")
        Integer quantity,

        @NotNull(message = "Đơn giá không được để trống")
        @DecimalMin(value = "0.00", message = "Đơn giá phải lớn hơn hoặc bằng 0")
        @Digits(integer = 17, fraction = 2, message = "Đơn giá tối đa 2 chữ số thập phân")
        BigDecimal unitPrice
) {}
