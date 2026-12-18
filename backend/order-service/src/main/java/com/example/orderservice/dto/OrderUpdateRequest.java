package com.example.orderservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record OrderUpdateRequest(
        @NotBlank(message = "Tên khách hàng không được để trống")
        @Size(max = 150, message = "Tên khách hàng tối đa 150 ký tự")
        String customerName,
        @NotBlank(message = "Số điện thoại không được để trống")
        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
        String customerPhone,
        @NotBlank(message = "Địa chỉ giao hàng không được để trống")
        @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
        String shippingAddress,
        @NotNull(message = "Tổng tiền không được để trống")
        @DecimalMin(value = "0.00", message = "Tổng tiền phải lớn hơn hoặc bằng 0")
        @Digits(integer = 17, fraction = 2, message = "Tổng tiền tối đa 2 chữ số thập phân")
        BigDecimal totalAmount,
        @NotBlank(message = "Trạng thái không được để trống")
        @Size(max = 30, message = "Trạng thái tối đa 30 ký tự")
        String status
) {}
