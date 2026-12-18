package com.example.orderservice.controller;

import com.example.orderservice.dto.OrderItemSaveRequest;
import com.example.orderservice.dto.OrderItemDetailResponse;
import com.example.orderservice.service.OrderItemService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/order-items")
public class OrderItemController {

    private final OrderItemService service;

    public OrderItemController(OrderItemService service) {
        this.service = service;
    }

    @GetMapping
    public List<OrderItemDetailResponse> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public OrderItemDetailResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    public ResponseEntity<OrderItemDetailResponse> create(@Valid @RequestBody OrderItemSaveRequest request) {
        OrderItemDetailResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/order-items/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public OrderItemDetailResponse update(@PathVariable Long id, @Valid @RequestBody OrderItemSaveRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
