package com.example.orderservice.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.example.orderservice.config.RabbitMQConfig;
import com.example.orderservice.dto.EmailMessage;

@Component
public class EmailProducer {
    private static final Logger log = LoggerFactory.getLogger(EmailProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public EmailProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendMessage(EmailMessage message) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.QUEUE_NAME, message
        );
        log.info("Đã gửi thông báo cho mã {}", message.orderId());
    }
}
