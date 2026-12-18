package com.example.paymentservice.messaging;

import com.example.paymentservice.config.RabbitMQConfig;
import com.example.paymentservice.dto.PaymentCompletedMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventProducer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public PaymentEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // Gửi đến payment.exchange với routing key payment.completed
    public void sendPaymentCompleted(PaymentCompletedMessage message) {
        String routingKey = "REFUNDED".equals(message.status())
                ? RabbitMQConfig.PAYMENT_REFUNDED_ROUTING_KEY : RabbitMQConfig.PAYMENT_COMPLETED_ROUTING_KEY;
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.PAYMENT_EXCHANGE,
                routingKey,
                message
        );
        log.info("Đã gửi trạng thái thanh toán {} cho đơn {}", message.status(), message.orderId());
    }
}
