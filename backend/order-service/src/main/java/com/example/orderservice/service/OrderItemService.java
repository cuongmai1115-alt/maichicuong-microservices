package com.example.orderservice.service;

import com.example.orderservice.dto.OrderItemSaveRequest;
import com.example.orderservice.dto.OrderItemDetailResponse;
import com.example.orderservice.entity.Order;
import com.example.orderservice.entity.OrderItem;
import com.example.orderservice.repository.OrderItemRepository;
import com.example.orderservice.repository.OrderRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class OrderItemService {

    private final OrderItemRepository repository;
    private final OrderRepository orderRepository;

    public OrderItemService(OrderItemRepository repository, OrderRepository orderRepository) {
        this.repository = repository;
        this.orderRepository = orderRepository;
    }

    public List<OrderItemDetailResponse> getAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public OrderItemDetailResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public OrderItemDetailResponse create(OrderItemSaveRequest request) {
        OrderItem item = new OrderItem();
        applyRequest(item, request);
        return toResponse(repository.saveAndFlush(item));
    }

    @Transactional
    public OrderItemDetailResponse update(Long id, OrderItemSaveRequest request) {
        OrderItem existing = findEntity(id);
        findDraftOrder(existing.getOrder().getId());
        applyRequest(existing, request);
        return toResponse(repository.saveAndFlush(existing));
    }

    @Transactional
    public void delete(Long id) {
        OrderItem entity = findEntity(id);
        findDraftOrder(entity.getOrder().getId());
        repository.delete(entity);
        repository.flush();
    }

    private void applyRequest(OrderItem item, OrderItemSaveRequest request) {
        item.setOrder(findDraftOrder(request.orderId()));
        item.setProductId(request.productId());
        item.setProductName(request.productName());
        item.setQuantity(request.quantity());
        item.setUnitPrice(request.unitPrice());
    }

    private OrderItem findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chi tiết đơn hàng: " + id));
    }

    private Order findDraftOrder(Long orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng: " + orderId));
        if (!"DRAFT".equals(order.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chỉ được thay đổi sản phẩm của đơn nháp");
        }
        return order;
    }

    private OrderItemDetailResponse toResponse(OrderItem item) {
        return new OrderItemDetailResponse(item.getId(), item.getOrder().getId(), item.getProductId(),
                item.getProductName(), item.getQuantity(), item.getUnitPrice());
    }
}
