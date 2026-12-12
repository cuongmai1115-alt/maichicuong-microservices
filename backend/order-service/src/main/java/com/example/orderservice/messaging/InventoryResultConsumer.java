package com.example.orderservice.messaging;

import com.example.orderservice.config.RabbitMQConfig;
import com.example.orderservice.dto.InventoryResultMessage;
import com.example.orderservice.service.OrderService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class InventoryResultConsumer {

    private final OrderService orderService;

    public InventoryResultConsumer(OrderService orderService) {
        this.orderService = orderService;
    }

    // Câu E: nhận kết quả xử lý tồn kho -> cập nhật trạng thái đơn hàng
    @RabbitListener(queues = RabbitMQConfig.INVENTORY_RESULT_QUEUE)
    public void receiveResult(InventoryResultMessage message) {
        System.out.println("Consumer - Nhận kết quả tồn kho: " + message);
        orderService.updateStatusFromInventory(message);
    }
}
