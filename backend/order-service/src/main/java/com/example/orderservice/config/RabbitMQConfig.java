package com.example.orderservice.config;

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

    public static final String QUEUE_NAME = "email.queue";

    // Câu D: Order Service -> Product Service (xử lý tồn kho khi đặt hàng)
    public static final String ORDER_EXCHANGE = "order.exchange";
    public static final String INVENTORY_QUEUE = "inventory.queue";
    public static final String ORDER_CREATED_ROUTING_KEY = "order.created";

    // Câu E: huỷ đơn -> Product Service cộng lại tồn kho
    public static final String RESTOCK_QUEUE = "inventory.restock.queue";
    public static final String ORDER_CANCELLED_ROUTING_KEY = "order.cancelled";
    public static final String FULFILLMENT_QUEUE = "inventory.fulfillment.queue";
    public static final String ORDER_FULFILLMENT_ROUTING_KEY = "order.fulfillment";

    // Câu E: Product/Inventory Service gửi kết quả xử lý tồn kho về Order Service
    public static final String INVENTORY_RESULT_QUEUE = "order.inventory-result.queue";
    public static final String INVENTORY_RESULT_ROUTING_KEY = "inventory.result";

    // Lab 05: huỷ đơn -> Payment Service hoàn tiền nếu đã thanh toán
    public static final String PAYMENT_REFUND_QUEUE = "payment.refund.queue";

    // Lab 05: Payment Service -> Order Service (cập nhật đơn đã thanh toán)
    public static final String PAYMENT_EXCHANGE = "payment.exchange";
    public static final String PAYMENT_RESULT_QUEUE = "order.payment-result.queue";
    public static final String PAYMENT_COMPLETED_ROUTING_KEY = "payment.completed";
    public static final String PAYMENT_REFUNDED_ROUTING_KEY = "payment.refunded";

    @Bean
    public Queue emailQueue() {
        return new Queue(QUEUE_NAME, true);
    }

    // Topic Exchange cho các sự kiện của đơn hàng
    @Bean
    public TopicExchange orderExchange() {
        return new TopicExchange(ORDER_EXCHANGE, true, false);
    }

    // Khai báo Queue ở cả Producer để Message không bị mất khi Consumer chưa chạy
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

    // Binding: order.exchange --(inventory.result)--> order.inventory-result.queue
    @Bean
    public Binding inventoryResultBinding() {
        return BindingBuilder
                .bind(inventoryResultQueue())
                .to(orderExchange())
                .with(INVENTORY_RESULT_ROUTING_KEY);
    }

    @Bean
    public Queue paymentRefundQueue() {
        return new Queue(PAYMENT_REFUND_QUEUE, true);
    }

    // Binding: order.exchange --(order.cancelled)--> payment.refund.queue
    @Bean
    public Binding paymentRefundBinding() {
        return BindingBuilder
                .bind(paymentRefundQueue())
                .to(orderExchange())
                .with(ORDER_CANCELLED_ROUTING_KEY);
    }

    @Bean
    public TopicExchange paymentExchange() {
        return new TopicExchange(PAYMENT_EXCHANGE, true, false);
    }

    @Bean
    public Queue paymentResultQueue() {
        return new Queue(PAYMENT_RESULT_QUEUE, true);
    }

    // Binding: payment.exchange --(payment.completed)--> order.payment-result.queue
    @Bean
    public Binding paymentResultBinding() {
        return BindingBuilder
                .bind(paymentResultQueue())
                .to(paymentExchange())
                .with(PAYMENT_COMPLETED_ROUTING_KEY);
    }

    @Bean
    public Binding paymentRefundedBinding() {
        return BindingBuilder.bind(paymentResultQueue()).to(paymentExchange()).with(PAYMENT_REFUNDED_ROUTING_KEY);
    }

    // Bước 14: chuyển đổi đối tượng Java <-> JSON khi gửi / nhận Message
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
