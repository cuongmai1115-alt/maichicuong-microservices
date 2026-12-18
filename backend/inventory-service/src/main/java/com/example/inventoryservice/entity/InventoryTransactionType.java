package com.example.inventoryservice.entity;

public enum InventoryTransactionType {
    IMPORT,   // Nhập kho
    EXPORT,   // Xuất kho
    RESERVE,  // Giữ hàng khi tạo đơn (OrderCreated)
    RELEASE,  // Hoàn giữ hàng khi hủy đơn (OrderCancelled)
    RESERVE_REJECTED, // Ghi nhận yêu cầu giữ hàng đã bị từ chối
    FULFILL // Xuất phần tồn đã giữ cho đơn giao thành công
}
