package com.example.inventoryservice.messaging;

import com.example.inventoryservice.config.RabbitMQConfig;
import com.example.inventoryservice.dto.InventoryResultMessage;
import com.example.inventoryservice.dto.OrderCancelledMessage;
import com.example.inventoryservice.dto.OrderCreatedMessage;
import com.example.inventoryservice.service.InventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class InventoryConsumer {

    private static final Logger log = LoggerFactory.getLogger(InventoryConsumer.class);

    private final InventoryService inventoryService;
    private final RabbitTemplate rabbitTemplate;

    public InventoryConsumer(InventoryService inventoryService, RabbitTemplate rabbitTemplate) {
        this.inventoryService = inventoryService;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = RabbitMQConfig.INVENTORY_QUEUE)
    public void receiveOrderCreated(OrderCreatedMessage message) {
        log.info("Consumer - Nhận OrderCreated: {}", message);
        publishResult(inventoryService.reserveForOrder(message));
    }

    private void publishResult(InventoryResultMessage result) {
        if (result.orderId() != null) {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    RabbitMQConfig.INVENTORY_RESULT_ROUTING_KEY,
                    result
            );
            log.info("Producer - Đã gửi InventoryResult: {}", result);
        }
    }

    @RabbitListener(queues = RabbitMQConfig.RESTOCK_QUEUE)
    public void receiveOrderCancelled(OrderCancelledMessage message) {
        log.info("Consumer - Nhận OrderCancelled: {}", message);
        inventoryService.releaseForCancelledOrder(message);
    }

    @RabbitListener(queues = RabbitMQConfig.FULFILLMENT_QUEUE)
    public void receiveOrderFulfillment(Long orderId) {
        publishResult(inventoryService.fulfillOrder(orderId));
    }
}
