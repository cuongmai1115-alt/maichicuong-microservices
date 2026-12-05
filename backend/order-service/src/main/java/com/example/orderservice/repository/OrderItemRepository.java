package com.example.orderservice.repository;

import com.example.orderservice.entity.OrderItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findAllByOrder_IdOrderByIdAsc(Long orderId);
}
