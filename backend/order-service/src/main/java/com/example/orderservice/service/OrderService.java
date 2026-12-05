package com.example.orderservice.service;

import com.example.orderservice.client.ProductClient;
import com.example.orderservice.dto.ProductResponse;
import com.example.orderservice.dto.OrderItemRequest;
import com.example.orderservice.dto.OrderCrudRequest;
import com.example.orderservice.dto.OrderCrudResponse;
import com.example.orderservice.dto.OrderItemResponse;
import com.example.orderservice.dto.OrderRequest;
import com.example.orderservice.dto.OrderResponse;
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
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository repository;
    private final OrderItemRepository orderItemRepository;
    private final ProductClient productClient;

    public OrderService(OrderRepository repository, OrderItemRepository orderItemRepository,
                        ProductClient productClient) {
        this.repository = repository;
        this.orderItemRepository = orderItemRepository;
        this.productClient = productClient;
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
            ProductResponse product = productClient.getById(itemRequest.productId());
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

        return new OrderResponse(savedOrder.getId(), totalAmount);
    }

    @Transactional
    public OrderCrudResponse update(Long id, OrderCrudRequest request) {
        Order existing = findOrderEntity(id);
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
