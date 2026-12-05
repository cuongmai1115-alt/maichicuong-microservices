package com.example.productservice.dto;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "Mã SKU không được để trống")
        @Size(max = 50, message = "Mã SKU tối đa 50 ký tự")
        String sku,
        @NotBlank(message = "Tên sản phẩm không được để trống")
        @Size(max = 200, message = "Tên sản phẩm tối đa 200 ký tự")
        String name,
        @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
        String description,
        @NotNull(message = "Giá không được để trống")
        @Positive(message = "Giá phải lớn hơn 0")
        @Digits(integer = 17, fraction = 2, message = "Giá tối đa 2 chữ số thập phân")
        BigDecimal price,
        @NotNull(message = "Số lượng không được để trống")
        @PositiveOrZero(message = "Số lượng phải lớn hơn hoặc bằng 0")
        Integer quantity,
        @NotNull(message = "Loại sản phẩm không được để trống")
        @Valid
        ProductReferenceRequest category,
        @NotNull(message = "Thương hiệu không được để trống")
        @Valid
        ProductReferenceRequest brand
) {}
