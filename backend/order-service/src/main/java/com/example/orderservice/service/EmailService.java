package com.example.orderservice.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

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
        System.out.println("Bắt đầu gửi Email đến: " + email);
        System.out.println(
                "Email Thread: " + Thread.currentThread().getName()
        );
        Thread.sleep(5000);
        System.out.println("Gửi Email thành công đến: " + email);
    }
}
