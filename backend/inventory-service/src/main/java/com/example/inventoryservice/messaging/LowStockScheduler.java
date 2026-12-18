package com.example.inventoryservice.messaging;

import com.example.inventoryservice.config.RabbitMQConfig;
import com.example.inventoryservice.dto.EmailMessage;
import com.example.inventoryservice.entity.Inventory;
import com.example.inventoryservice.service.InventoryService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Lab 05 Câu C mục 4: tác vụ định kỳ cảnh báo sản phẩm sắp hết hàng qua RabbitMQ
@Component
public class LowStockScheduler {

    private static final Logger log = LoggerFactory.getLogger(LowStockScheduler.class);

    private final InventoryService inventoryService;
    private final RabbitTemplate rabbitTemplate;
    private final int threshold;

    public LowStockScheduler(InventoryService inventoryService,
                             RabbitTemplate rabbitTemplate,
                             @Value("${app.scheduler.low-stock-threshold:5}") int threshold) {
        this.inventoryService = inventoryService;
        this.rabbitTemplate = rabbitTemplate;
        this.threshold = threshold;
    }

    @Scheduled(fixedRateString = "${app.scheduler.low-stock-interval-ms:10800000}", initialDelay = 60000)
    public void checkLowStock() {
        List<Inventory> lowStock = inventoryService.findLowStockItems(threshold);
        if (lowStock.isEmpty()) {
            return;
        }
        String summary = lowStock.stream()
                .map(i -> "SP#" + i.getProductId() + "(còn " + i.getAvailableQuantity() + ")")
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
        log.warn("Cảnh báo tồn kho thấp (<= {}): {}", threshold, summary);
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EMAIL_QUEUE,
                new EmailMessage(lowStock.get(0).getProductId(), "Quản trị viên", "admin@store.local",
                        "Cảnh báo tồn kho thấp", summary)
        );
    }
}
