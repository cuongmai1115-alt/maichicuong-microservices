package com.example.orderservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    // @Async
    public void sendEmail() throws InterruptedException {
        System.out.println("Bắt đầu gửi Email");
        System.out.println(
                "Email Thread: " + Thread.currentThread().getName()
        );
        Thread.sleep(5000);
        System.out.println("Gửi Email thành công");
    }

    // Bước 14: gửi Email đến địa chỉ lấy từ Message JSON
    public void sendEmail(String email) throws InterruptedException {
        log.info("Bắt đầu mô phỏng gửi email");
        Thread.sleep(5000);
        log.info("Hoàn tất mô phỏng gửi email");
    }
}
