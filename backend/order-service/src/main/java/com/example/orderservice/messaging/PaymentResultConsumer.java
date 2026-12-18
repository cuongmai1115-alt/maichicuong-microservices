package com.example.orderservice.messaging;

import com.example.orderservice.config.RabbitMQConfig;
import com.example.orderservice.dto.PaymentCompletedMessage;
import com.example.orderservice.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentResultConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentResultConsumer.class);

    private final OrderService orderService;

    public PaymentResultConsumer(OrderService orderService) {
        this.orderService = orderService;
    }

    // Nhận sự kiện payment.completed từ Payment Service -> cập nhật đơn đã thanh toán
    @RabbitListener(queues = RabbitMQConfig.PAYMENT_RESULT_QUEUE)
    public void receivePaymentCompleted(PaymentCompletedMessage message) {
        log.info("Consumer - Nhận PaymentCompleted: {}", message);
        orderService.markOrderPaid(message);
    }
}
