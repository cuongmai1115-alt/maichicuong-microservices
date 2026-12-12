package com.example.productservice.service;

import com.example.productservice.dto.InventoryResultMessage;
import com.example.productservice.dto.OrderCancelledMessage;
import com.example.productservice.dto.OrderCreatedMessage;
import com.example.productservice.entity.Product;
import com.example.productservice.repository.ProductRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final ProductRepository productRepository;

    public InventoryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Trừ tồn kho theo đơn hàng. Có lỗi thì không trừ sản phẩm nào.
    @Transactional
    public InventoryResultMessage processOrder(OrderCreatedMessage message) {
        // 1. Kiểm tra dữ liệu Message
        String error = validate(message);
        if (error != null) {
            System.out.println("Message không hợp lệ: " + error + " -> bỏ qua, không trừ kho");
            Long orderId = (message == null) ? null : message.orderId();
            return new InventoryResultMessage(orderId, false, error);
        }

        // 2. Kiểm tra tồn kho của tất cả sản phẩm trước khi trừ
        List<Product> products = new ArrayList<>();
        for (OrderCreatedMessage.Item item : message.items()) {
            Product product = productRepository.findById(item.productId()).orElse(null);
            if (product == null) {
                String reason = "Không tìm thấy sản phẩm " + item.productId();
                System.out.println("Đơn " + message.orderId() + ": " + reason + " -> không trừ kho");
                return new InventoryResultMessage(message.orderId(), false, reason);
            }
            if (product.getQuantity() < item.quantity()) {
                String reason = "Sản phẩm " + product.getName() + " không đủ tồn kho (còn "
                        + product.getQuantity() + ", cần " + item.quantity() + ")";
                System.out.println("Đơn " + message.orderId() + ": " + reason + " -> không trừ kho");
                return new InventoryResultMessage(message.orderId(), false, reason);
            }
            products.add(product);
        }

        // 3. Trừ tồn kho
        for (int i = 0; i < products.size(); i++) {
            Product product = products.get(i);
            int quantity = message.items().get(i).quantity();
            product.setQuantity(product.getQuantity() - quantity);
            System.out.println("Trừ kho: " + product.getName() + " - " + quantity
                    + " -> còn " + product.getQuantity());
        }
        productRepository.saveAll(products);
        System.out.println("Đơn " + message.orderId() + ": xử lý tồn kho thành công");
        return new InventoryResultMessage(message.orderId(), true, null);
    }

    // Câu E: huỷ đơn -> cộng lại số lượng đã trừ
    @Transactional
    public void restock(OrderCancelledMessage message) {
        if (message == null || message.orderId() == null || message.items() == null) {
            System.out.println("Message huỷ đơn không hợp lệ -> bỏ qua");
            return;
        }
        for (OrderCancelledMessage.Item item : message.items()) {
            if (item == null || item.productId() == null || item.quantity() == null || item.quantity() <= 0) {
                continue;
            }
            Product product = productRepository.findById(item.productId()).orElse(null);
            if (product == null) {
                System.out.println("Huỷ đơn " + message.orderId() + ": không tìm thấy sản phẩm " + item.productId());
                continue;
            }
            product.setQuantity(product.getQuantity() + item.quantity());
            productRepository.save(product);
            System.out.println("Hoàn kho: " + product.getName() + " + " + item.quantity()
                    + " -> còn " + product.getQuantity());
        }
        System.out.println("Đơn " + message.orderId() + ": đã hoàn kho do huỷ đơn");
    }

    private String validate(OrderCreatedMessage message) {
        if (message == null || message.orderId() == null || message.orderId() <= 0) {
            return "orderId không hợp lệ";
        }
        if (message.items() == null || message.items().isEmpty()) {
            return "đơn hàng không có sản phẩm";
        }
        for (OrderCreatedMessage.Item item : message.items()) {
            if (item == null || item.productId() == null || item.productId() <= 0) {
                return "productId không hợp lệ";
            }
            if (item.quantity() == null || item.quantity() <= 0) {
                return "số lượng của sản phẩm " + item.productId() + " phải lớn hơn 0";
            }
        }
        return null;
    }
}
