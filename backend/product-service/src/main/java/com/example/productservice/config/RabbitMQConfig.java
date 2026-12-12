package com.example.productservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String ORDER_EXCHANGE = "order.exchange";
    public static final String INVENTORY_QUEUE = "inventory.queue";
    public static final String ORDER_CREATED_ROUTING_KEY = "order.created";

    // Câu E: huỷ đơn -> cộng lại tồn kho
    public static final String RESTOCK_QUEUE = "inventory.restock.queue";
    public static final String ORDER_CANCELLED_ROUTING_KEY = "order.cancelled";

    // Câu E: gửi kết quả xử lý tồn kho về Order Service
    public static final String INVENTORY_RESULT_QUEUE = "order.inventory-result.queue";
    public static final String INVENTORY_RESULT_ROUTING_KEY = "inventory.result";

    @Bean
    public TopicExchange orderExchange() {
        return new TopicExchange(ORDER_EXCHANGE, true, false);
    }

    @Bean
    public Queue inventoryQueue() {
        return new Queue(INVENTORY_QUEUE, true);
    }

    // Binding: order.exchange --(order.created)--> inventory.queue
    @Bean
    public Binding inventoryBinding() {
        return BindingBuilder
                .bind(inventoryQueue())
                .to(orderExchange())
                .with(ORDER_CREATED_ROUTING_KEY);
    }

    @Bean
    public Queue restockQueue() {
        return new Queue(RESTOCK_QUEUE, true);
    }

    // Binding: order.exchange --(order.cancelled)--> inventory.restock.queue
    @Bean
    public Binding restockBinding() {
        return BindingBuilder
                .bind(restockQueue())
                .to(orderExchange())
                .with(ORDER_CANCELLED_ROUTING_KEY);
    }

    // Khai báo cả Queue nhận kết quả để kết quả không bị mất khi Order Service chưa chạy
    @Bean
    public Queue inventoryResultQueue() {
        return new Queue(INVENTORY_RESULT_QUEUE, true);
    }

    @Bean
    public Binding inventoryResultBinding() {
        return BindingBuilder
                .bind(inventoryResultQueue())
                .to(orderExchange())
                .with(INVENTORY_RESULT_ROUTING_KEY);
    }

    // Chuyển JSON trong Message thành đối tượng Java
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
