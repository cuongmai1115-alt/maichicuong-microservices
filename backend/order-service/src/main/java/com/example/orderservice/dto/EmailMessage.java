package com.example.orderservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EmailMessage(
        @NotNull(message = "Mã đơn hàng không được để trống")
        @Positive(message = "Mã đơn hàng phải lớn hơn 0")
        Long orderId,

        @NotBlank(message = "Tên khách hàng không được để trống")
        String customerName,

        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không đúng định dạng")
        String email,
        String subject,
        String body
) {
    public EmailMessage(Long orderId, String customerName, String email) {
        this(orderId, customerName, email, "Xác nhận đơn hàng", "Đơn hàng #" + orderId + " đã được xác nhận");
    }
}
