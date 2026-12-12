package com.example.orderservice.controller;

import org.springframework.web.bind.annotation.*;
import com.example.orderservice.dto.EmailMessage;
import com.example.orderservice.messaging.EmailProducer;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/demo")
public class AsyncDemoController {

    private final EmailProducer emailProducer;

    public AsyncDemoController(EmailProducer emailProducer) {
        this.emailProducer = emailProducer;
    }

    @PostMapping("/order")
    public String createOrder(@Valid @RequestBody EmailMessage request)
            throws InterruptedException {
        System.out.println("Bắt đầu đặt hàng");
        System.out.println(
                "Request Thread: " + Thread.currentThread().getName()
        );
        Thread.sleep(1000); // Mô phỏng xử lý đơn hàng
        System.out.println("Lưu đơn hàng thành công");
        // emailService.sendEmail();
        // emailProducer.sendMessage("Gửi Email xác nhận đơn hàng");
        emailProducer.sendMessage(request);
        System.out.println("Trả Response cho Client");
        return "Đặt hàng thành công";
    }
}
