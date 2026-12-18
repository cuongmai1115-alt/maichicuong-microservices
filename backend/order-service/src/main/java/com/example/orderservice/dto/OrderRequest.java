package com.example.orderservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record OrderRequest(
        @Positive(message = "Mã khách hàng phải lớn hơn 0")
        Long customerId,

        @Positive(message = "Mã địa chỉ phải lớn hơn 0")
        Long addressId,

        @Size(max = 150, message = "Tên khách hàng tối đa 150 ký tự")
        String customerName,

        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
        String customerPhone,

        @Size(max = 500, message = "Địa chỉ giao hàng tối đa 500 ký tự")
        String shippingAddress,

        @Valid
        List<@NotNull @Valid OrderItemRequest> items,

        @DecimalMin(value = "0.00", message = "Tổng tiền phải lớn hơn hoặc bằng 0")
        @Digits(integer = 17, fraction = 2, message = "Tổng tiền tối đa 2 chữ số thập phân")
        BigDecimal totalAmount,

        @Size(max = 30, message = "Trạng thái tối đa 30 ký tự")
        String status
) {
    @AssertTrue(message = "Đơn hàng cần có sản phẩm hoặc tổng tiền")
    public boolean isItemsOrTotalAmountValid() {
        return (items != null && !items.isEmpty()) || totalAmount != null;
    }

    @AssertTrue(message = "Cần cung cấp customerId hoặc đầy đủ tên, số điện thoại và địa chỉ giao hàng")
    public boolean isCustomerInfoValid() {
        if (customerId != null) {
            return true;
        }
        return customerName != null && !customerName.isBlank()
                && customerPhone != null && !customerPhone.isBlank()
                && shippingAddress != null && !shippingAddress.isBlank();
    }

    @AssertTrue(message = "Mỗi sản phẩm chỉ được xuất hiện một lần trong đơn hàng")
    public boolean isProductIdsUnique() {
        if (items == null) return true;
        return items.stream().filter(item -> item != null && item.productId() != null)
                .map(OrderItemRequest::productId).distinct().count()
                == items.stream().filter(item -> item != null && item.productId() != null).count();
    }
}
