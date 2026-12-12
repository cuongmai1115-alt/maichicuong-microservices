package com.example.orderservice.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import com.example.orderservice.config.RabbitMQConfig;
import com.example.orderservice.dto.EmailMessage;
import com.example.orderservice.service.EmailService;

@Component
public class EmailConsumer {

    private final EmailService emailService;

    public EmailConsumer(EmailService emailService) {
        this.emailService = emailService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void receiveMessage(EmailMessage message)
            throws InterruptedException {
        System.out.println("Consumer - Nhận Message: " + message);
        System.out.println("Mã đơn hàng: " + message.orderId());
        System.out.println("Khách hàng: " + message.customerName());
        System.out.println("Email: " + message.email());
        System.out.println(
                "Consumer Thread: " + Thread.currentThread().getName()
        );
        emailService.sendEmail(message.email());
    }
}
