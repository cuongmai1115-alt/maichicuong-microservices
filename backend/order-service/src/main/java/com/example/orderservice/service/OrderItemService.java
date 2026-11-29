package com.example.orderservice.service;

import com.example.orderservice.entity.OrderItem;
import com.example.orderservice.repository.OrderItemRepository;
import com.example.orderservice.entity.Order;
import com.example.orderservice.repository.OrderRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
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

    public List<OrderItem> getAll() {
        return repository.findAll();
    }

    public OrderItem getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OrderItem not found: " + id));
    }

    @Transactional
    public OrderItem create(OrderItem entity) {
        entity.setId(null);
        entity.setOrder(resolveOrder(entity.getOrder()));
        return save(entity);
    }

    @Transactional
    public OrderItem update(Long id, OrderItem entity) {
        OrderItem existing = getById(id);
        existing.setOrder(resolveOrder(entity.getOrder()));
        existing.setProductId(entity.getProductId());
        existing.setProductName(entity.getProductName());
        existing.setQuantity(entity.getQuantity());
        existing.setUnitPrice(entity.getUnitPrice());
        return save(existing);
    }

    @Transactional
    public void delete(Long id) {
        OrderItem entity = getById(id);
        try {
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot delete OrderItem because it is referenced by other data.", exception);
        }
    }

    private OrderItem save(OrderItem entity) {
        try {
            return repository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A unique value or relationship conflicts with existing data.", exception);
        }
    }

    private Order resolveOrder(Order reference) {
        if (reference == null || reference.getId() == null || reference.getId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "order.id must be a positive number.");
        }
        return orderRepository.findById(reference.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + reference.getId()));
    }
}
