package com.example.productservice.messaging;

import com.example.productservice.config.RabbitMQConfig;
import com.example.productservice.dto.InventoryResultMessage;
import com.example.productservice.dto.OrderCancelledMessage;
import com.example.productservice.dto.OrderCreatedMessage;
import com.example.productservice.service.InventoryService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class InventoryConsumer {

    private final InventoryService inventoryService;
    private final RabbitTemplate rabbitTemplate;

    public InventoryConsumer(InventoryService inventoryService, RabbitTemplate rabbitTemplate) {
        this.inventoryService = inventoryService;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = RabbitMQConfig.INVENTORY_QUEUE)
    public void receiveOrderCreated(OrderCreatedMessage message) {
        System.out.println("Consumer - Nhận OrderCreated: " + message);
        System.out.println(
                "Consumer Thread: " + Thread.currentThread().getName()
        );
        InventoryResultMessage result = inventoryService.processOrder(message);

        // Câu E: gửi kết quả về Order Service để cập nhật trạng thái đơn
        if (result.orderId() != null) {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    RabbitMQConfig.INVENTORY_RESULT_ROUTING_KEY,
                    result
            );
            System.out.println("Producer - Đã gửi kết quả tồn kho: " + result);
        }
    }

    // Câu E: huỷ đơn -> cộng lại tồn kho
    @RabbitListener(queues = RabbitMQConfig.RESTOCK_QUEUE)
    public void receiveOrderCancelled(OrderCancelledMessage message) {
        System.out.println("Consumer - Nhận OrderCancelled: " + message);
        inventoryService.restock(message);
    }
}
