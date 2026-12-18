package com.example.orderservice.messaging;

import com.example.orderservice.dto.EmailMessage;
import com.example.orderservice.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Lab 05 Câu C mục 4: tổng hợp đơn hàng chưa xử lý định kỳ và gửi thông báo qua RabbitMQ
@Component
public class OrderPendingScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrderPendingScheduler.class);

    private final OrderRepository orderRepository;
    private final EmailProducer emailProducer;

    public OrderPendingScheduler(OrderRepository orderRepository, EmailProducer emailProducer) {
        this.orderRepository = orderRepository;
        this.emailProducer = emailProducer;
    }

    @Scheduled(fixedRateString = "${app.scheduler.pending-orders-interval-ms:10800000}", initialDelay = 60000)
    public void reportPendingOrders() {
        long pendingCount = orderRepository.countByStatus("PENDING");
        if (pendingCount == 0) {
            return;
        }
        log.info("Tổng hợp định kỳ: hiện có {} đơn hàng đang ở trạng thái PENDING", pendingCount);
        emailProducer.sendMessage(new EmailMessage(
                pendingCount,
                "Tổng hợp " + pendingCount + " đơn hàng đang chờ xử lý",
                "admin@store.local", "Tổng hợp đơn hàng chờ xử lý",
                "Có " + pendingCount + " đơn hàng đang chờ xử lý"
        ));
    }
}
