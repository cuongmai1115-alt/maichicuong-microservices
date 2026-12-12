package com.example.orderservice.service;

import com.example.orderservice.client.ProductClient;
import com.example.orderservice.dto.ProductResponse;
import com.example.orderservice.dto.OrderItemRequest;
import com.example.orderservice.dto.OrderCrudRequest;
import com.example.orderservice.dto.OrderCrudResponse;
import com.example.orderservice.dto.OrderItemResponse;
import com.example.orderservice.dto.OrderRequest;
import com.example.orderservice.dto.OrderResponse;
import com.example.orderservice.dto.OrderCreatedMessage;
import com.example.orderservice.dto.OrderCancelledMessage;
import com.example.orderservice.dto.InventoryResultMessage;
import com.example.orderservice.messaging.OrderEventProducer;
import com.example.orderservice.entity.Order;
import com.example.orderservice.entity.OrderItem;
import com.example.orderservice.repository.OrderItemRepository;
import com.example.orderservice.repository.OrderRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository repository;
    private final OrderItemRepository orderItemRepository;
    private final ProductClient productClient;
    private final OrderEventProducer orderEventProducer;

    public OrderService(OrderRepository repository, OrderItemRepository orderItemRepository,
                        ProductClient productClient, OrderEventProducer orderEventProducer) {
        this.repository = repository;
        this.orderItemRepository = orderItemRepository;
        this.productClient = productClient;
        this.orderEventProducer = orderEventProducer;
    }

    public List<OrderCrudResponse> getAll() {
        return repository.findAll().stream().map(this::toCrudResponse).toList();
    }

    public OrderCrudResponse getById(Long id) {
        return toCrudResponse(findOrderEntity(id));
    }

    public ProductResponse getProduct(Long productId) {
        return productClient.getById(productId);
    }

    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        if (request.items() == null || request.items().isEmpty()) {
            Order order = new Order();
            order.setCustomerName(request.customerName());
            order.setCustomerPhone(request.customerPhone());
            order.setShippingAddress(request.shippingAddress());
            order.setTotalAmount(request.totalAmount());
            if (request.status() != null && !request.status().isBlank()) {
                order.setStatus(request.status());
            }
            Order savedOrder = repository.saveAndFlush(order);
            return new OrderResponse(savedOrder.getId(), savedOrder.getTotalAmount());
        }

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.items()) {
            // Giao tiếp đồng bộ (RestClient): lấy sản phẩm và kiểm tra tồn kho trước khi đặt hàng
            ProductResponse product = productClient.getById(itemRequest.productId());
            if (product.quantity() != null && product.quantity() < itemRequest.quantity()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Sản phẩm " + product.name() + " chỉ còn " + product.quantity() + " trong kho");
            }
            BigDecimal unitPrice = product.price();
            BigDecimal itemAmount = unitPrice.multiply(BigDecimal.valueOf(itemRequest.quantity()));
            totalAmount = totalAmount.add(itemAmount);

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.id());
            orderItem.setProductName(product.name());
            orderItem.setQuantity(itemRequest.quantity());
            orderItem.setUnitPrice(unitPrice);
            orderItems.add(orderItem);
        }

        Order order = new Order();
        order.setCustomerName(request.customerName());
        order.setCustomerPhone(request.customerPhone());
        order.setShippingAddress(request.shippingAddress());
        order.setTotalAmount(totalAmount);
        Order savedOrder = repository.saveAndFlush(order);

        orderItems.forEach(orderItem -> orderItem.setOrder(savedOrder));
        orderItemRepository.saveAll(orderItems);

        // Giao tiếp bất đồng bộ (RabbitMQ): yêu cầu Product Service trừ tồn kho
        List<OrderCreatedMessage.Item> messageItems = orderItems.stream()
                .map(item -> new OrderCreatedMessage.Item(item.getProductId(), item.getQuantity()))
                .toList();
        OrderCreatedMessage message = new OrderCreatedMessage(savedOrder.getId(), messageItems);
        sendAfterCommit(message);

        return new OrderResponse(savedOrder.getId(), totalAmount);
    }

    // Chỉ gửi Message sau khi đơn hàng đã được lưu thành công vào CSDL
    private void sendAfterCommit(OrderCreatedMessage message) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                orderEventProducer.sendOrderCreated(message);
            }
        });
    }

    // ===== Câu E: trạng thái đơn theo kết quả tồn kho, huỷ đơn hoàn kho =====
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_CONFIRMED = "CONFIRMED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String STATUS_CANCELLED = "CANCELLED";

    // Đơn đã được Product Service trừ kho khi ở các trạng thái này
    private boolean isStockDeducted(String status) {
        return STATUS_CONFIRMED.equals(status) || "PROCESSING".equals(status)
                || "SHIPPED".equals(status) || "DELIVERED".equals(status);
    }

    // Nhận kết quả từ Product Service: thành công -> CONFIRMED, thất bại -> REJECTED
    @Transactional
    public void updateStatusFromInventory(InventoryResultMessage result) {
        if (result.orderId() == null) {
            System.out.println("Bỏ qua kết quả tồn kho không có orderId");
            return;
        }
        Order order = repository.findById(result.orderId()).orElse(null);
        if (order == null) {
            System.out.println("Không tìm thấy đơn hàng " + result.orderId() + " để cập nhật trạng thái");
            return;
        }

        // Đơn bị huỷ trong lúc chờ xử lý kho nhưng kho vẫn đã trừ -> cộng lại
        if (STATUS_CANCELLED.equals(order.getStatus())) {
            if (result.success()) {
                sendCancelledAfterCommit(order.getId());
            }
            return;
        }
        // Chỉ cập nhật đơn đang chờ xử lý kho
        if (!STATUS_PENDING.equals(order.getStatus())) {
            return;
        }

        order.setStatus(result.success() ? STATUS_CONFIRMED : STATUS_REJECTED);
        repository.save(order);
        System.out.println("Đơn hàng " + order.getId() + " -> " + order.getStatus()
                + (result.success() ? "" : " (" + result.reason() + ")"));
    }

    private void sendCancelledAfterCommit(Long orderId) {
        List<OrderCancelledMessage.Item> items = orderItemRepository.findAllByOrder_IdOrderByIdAsc(orderId)
                .stream()
                .map(item -> new OrderCancelledMessage.Item(item.getProductId(), item.getQuantity()))
                .toList();
        if (items.isEmpty()) {
            return;
        }
        OrderCancelledMessage message = new OrderCancelledMessage(orderId, items);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                orderEventProducer.sendOrderCancelled(message);
            }
        });
    }

    @Transactional
    public OrderCrudResponse update(Long id, OrderCrudRequest request) {
        Order existing = findOrderEntity(id);
        String oldStatus = existing.getStatus();
        String newStatus = request.status();

        // Câu E: đơn đã huỷ thì không đổi sang trạng thái khác được
        if (STATUS_CANCELLED.equals(oldStatus) && !STATUS_CANCELLED.equals(newStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Đơn hàng #" + id + " đã huỷ, không thể đổi trạng thái");
        }
        // Câu E: huỷ đơn đã trừ kho -> gửi Message để Product Service cộng lại tồn kho
        if (!STATUS_CANCELLED.equals(oldStatus) && STATUS_CANCELLED.equals(newStatus)
                && isStockDeducted(oldStatus)) {
            sendCancelledAfterCommit(existing.getId());
        }

        existing.setCustomerName(request.customerName());
        existing.setCustomerPhone(request.customerPhone());
        existing.setShippingAddress(request.shippingAddress());
        existing.setTotalAmount(request.totalAmount());
        existing.setStatus(request.status());
        return toCrudResponse(save(existing));
    }

    @Transactional
    public void delete(Long id) {
        Order entity = findOrderEntity(id);
        try {
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot delete Order because it is referenced by other data.", exception);
        }
    }

    private Order save(Order entity) {
        try {
            return repository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A unique value or relationship conflicts with existing data.", exception);
        }
    }

    private OrderCrudResponse toCrudResponse(Order order) {
        List<OrderItemResponse> items = orderItemRepository.findAllByOrder_IdOrderByIdAsc(order.getId())
                .stream()
                .map(item -> new OrderItemResponse(item.getId(), item.getProductId(), item.getProductName(),
                        item.getQuantity(), item.getUnitPrice()))
                .toList();
        return new OrderCrudResponse(order.getId(), order.getCustomerName(), order.getCustomerPhone(),
                order.getShippingAddress(), order.getTotalAmount(), order.getStatus(), order.getCreatedAt(), items);
    }

    private Order findOrderEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + id));
    }
}
