package com.example.paymentservice.messaging;

import com.example.paymentservice.config.RabbitMQConfig;
import com.example.paymentservice.dto.OrderCancelledMessage;
import com.example.paymentservice.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class OrderCancelledConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderCancelledConsumer.class);

    private final PaymentService paymentService;

    public OrderCancelledConsumer(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Nhận sự kiện order.cancelled -> hoàn tiền nếu đơn đã thanh toán
    @RabbitListener(queues = RabbitMQConfig.PAYMENT_REFUND_QUEUE)
    public void receiveOrderCancelled(OrderCancelledMessage message) {
        log.info("Consumer - Nhận OrderCancelled để kiểm tra hoàn tiền: {}", message);
        paymentService.refundByCancelledOrder(message);
    }
}
