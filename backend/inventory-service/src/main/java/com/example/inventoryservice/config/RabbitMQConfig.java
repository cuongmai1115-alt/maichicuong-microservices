package com.example.inventoryservice.config;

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

    public static final String RESTOCK_QUEUE = "inventory.restock.queue";
    public static final String ORDER_CANCELLED_ROUTING_KEY = "order.cancelled";
    public static final String FULFILLMENT_QUEUE = "inventory.fulfillment.queue";
    public static final String ORDER_FULFILLMENT_ROUTING_KEY = "order.fulfillment";

    public static final String INVENTORY_RESULT_QUEUE = "order.inventory-result.queue";
    public static final String INVENTORY_RESULT_ROUTING_KEY = "inventory.result";

    public static final String EMAIL_QUEUE = "email.queue";

    @Bean
    public TopicExchange orderExchange() {
        return new TopicExchange(ORDER_EXCHANGE, true, false);
    }

    @Bean
    public Queue inventoryQueue() {
        return new Queue(INVENTORY_QUEUE, true);
    }

    @Bean
    public Binding inventoryBinding() {
        return BindingBuilder.bind(inventoryQueue())
                .to(orderExchange())
                .with(ORDER_CREATED_ROUTING_KEY);
    }

    @Bean
    public Queue restockQueue() {
        return new Queue(RESTOCK_QUEUE, true);
    }

    @Bean
    public Binding restockBinding() {
        return BindingBuilder.bind(restockQueue())
                .to(orderExchange())
                .with(ORDER_CANCELLED_ROUTING_KEY);
    }

    @Bean
    public Queue fulfillmentQueue() {
        return new Queue(FULFILLMENT_QUEUE, true);
    }

    @Bean
    public Binding fulfillmentBinding() {
        return BindingBuilder.bind(fulfillmentQueue()).to(orderExchange()).with(ORDER_FULFILLMENT_ROUTING_KEY);
    }

    @Bean
    public Queue inventoryResultQueue() {
        return new Queue(INVENTORY_RESULT_QUEUE, true);
    }

    @Bean
    public Binding inventoryResultBinding() {
        return BindingBuilder.bind(inventoryResultQueue())
                .to(orderExchange())
                .with(INVENTORY_RESULT_ROUTING_KEY);
    }

    @Bean
    public Queue emailQueue() {
        return new Queue(EMAIL_QUEUE, true);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
