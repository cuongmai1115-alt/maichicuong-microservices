package com.example.orderservice.service;

import com.example.orderservice.client.ProductClient;
import com.example.orderservice.dto.ProductResponse;
import com.example.orderservice.entity.Order;
import com.example.orderservice.repository.OrderRepository;

import java.time.LocalDateTime;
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
    private final ProductClient productClient;

    public OrderService(OrderRepository repository, ProductClient productClient) {
        this.repository = repository;
        this.productClient = productClient;
    }

    public List<Order> getAll() {
        return repository.findAll();
    }

    public Order getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + id));
    }

    public ProductResponse getProduct(Long productId) {
        return productClient.getById(productId);
    }

    @Transactional
    public Order create(Order entity) {
        entity.setId(null);
        entity.setCreatedAt(LocalDateTime.now());
        return save(entity);
    }

    @Transactional
    public Order update(Long id, Order entity) {
        Order existing = getById(id);
        existing.setCustomerName(entity.getCustomerName());
        existing.setCustomerPhone(entity.getCustomerPhone());
        existing.setShippingAddress(entity.getShippingAddress());
        existing.setTotalAmount(entity.getTotalAmount());
        existing.setStatus(entity.getStatus());
        return save(existing);
    }

    @Transactional
    public void delete(Long id) {
        Order entity = getById(id);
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
}
