package com.example.orderservice.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import com.example.orderservice.config.RabbitMQConfig;
import com.example.orderservice.dto.EmailMessage;

@Component
public class EmailProducer {

    private final RabbitTemplate rabbitTemplate;

    public EmailProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendMessage(EmailMessage message) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.QUEUE_NAME, message
        );
        System.out.println("Producer - Đã gọi gửi Message: " + message);
    }
}
