package com.example.orderservice.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.example.orderservice.config.RabbitMQConfig;
import com.example.orderservice.dto.EmailMessage;
import com.example.orderservice.service.EmailService;

@Component
public class EmailConsumer {
    private static final Logger log = LoggerFactory.getLogger(EmailConsumer.class);

    private final EmailService emailService;

    public EmailConsumer(EmailService emailService) {
        this.emailService = emailService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void receiveMessage(EmailMessage message)
            throws InterruptedException {
        if (message == null || message.email() == null || message.email().isBlank()) {
            log.warn("Bỏ qua thông báo thiếu người nhận");
            return;
        }
        log.info("Nhận thông báo cho mã {}", message.orderId());
        emailService.sendEmail(message.email());
    }
}
