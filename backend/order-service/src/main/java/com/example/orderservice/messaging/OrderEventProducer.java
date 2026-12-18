package com.example.orderservice.messaging;

import com.example.orderservice.config.RabbitMQConfig;
import com.example.orderservice.dto.OrderCancelledMessage;
import com.example.orderservice.dto.OrderCreatedMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderEventProducer {

    private final RabbitTemplate rabbitTemplate;

    public OrderEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // Gửi đến order.exchange với routing key order.created
    public void sendOrderCreated(OrderCreatedMessage message) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.ORDER_EXCHANGE,
                RabbitMQConfig.ORDER_CREATED_ROUTING_KEY,
                message
        );
        System.out.println("Producer - Đã gửi OrderCreated: " + message);
    }

    // Câu E: gửi đến order.exchange với routing key order.cancelled
    public void sendOrderCancelled(OrderCancelledMessage message) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.ORDER_EXCHANGE,
                RabbitMQConfig.ORDER_CANCELLED_ROUTING_KEY,
                message
        );
        System.out.println("Producer - Đã gửi OrderCancelled: " + message);
    }

    public void sendOrderFulfillment(Long orderId) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.ORDER_EXCHANGE, RabbitMQConfig.ORDER_FULFILLMENT_ROUTING_KEY, orderId);
    }
}
