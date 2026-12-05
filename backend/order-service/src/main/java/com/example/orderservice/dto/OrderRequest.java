package com.example.orderservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record OrderRequest(
        @NotBlank(message = "Tên khách hàng không được để trống")
        @Size(max = 150)
        String customerName,

        @NotBlank(message = "Số điện thoại không được để trống")
        @Size(max = 20)
        String customerPhone,

        @NotBlank(message = "Địa chỉ giao hàng không được để trống")
        @Size(max = 500)
        String shippingAddress,

        @NotEmpty(message = "Đơn hàng phải có sản phẩm")
        List<@NotNull @Valid OrderItemRequest> items
) {}
