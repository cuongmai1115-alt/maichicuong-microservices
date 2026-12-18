package com.example.orderservice.controller;

import com.example.orderservice.dto.OrderUpdateRequest;
import com.example.orderservice.dto.OrderDetailResponse;
import com.example.orderservice.dto.OrderRequest;
import com.example.orderservice.dto.OrderResponse;
import com.example.orderservice.service.OrderService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping
    public Object getAll(@RequestParam(required = false) Long customerId,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) String keyword,
                         @RequestParam(required = false) Integer page,
                         @RequestParam(required = false) Integer size) {
        if (customerId == null && status == null && keyword == null && page == null && size == null) {
            return service.getAll();
        }
        Sort sort = Sort.by(Sort.Direction.DESC, "id");
        boolean paged = page != null || size != null;
        Pageable pageable = paged
                ? PageRequest.of(Math.max(page == null ? 0 : page, 0),
                        Math.min(Math.max(size == null ? 10 : size, 1), 100), sort)
                : Pageable.unpaged(sort);
        Page<OrderDetailResponse> result = service.search(customerId, status, keyword, pageable);
        if (!paged) {
            return result.getContent();
        }
        return Map.of("content", result.getContent(), "page", result.getNumber(), "size", result.getSize(),
                "totalElements", result.getTotalElements(), "totalPages", result.getTotalPages());
    }

    @GetMapping("/{id}")
    public OrderDetailResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request) {
        OrderResponse created = service.createOrder(request);
        return ResponseEntity
                .created(URI.create("/api/orders/" + created.id()))
                .body(created);
    }

    @PutMapping("/{id}")
    public OrderDetailResponse update(@PathVariable Long id, @Valid @RequestBody OrderUpdateRequest request) {
        return service.update(id, request);
    }

    @PutMapping("/{id}/cancel")
    public OrderDetailResponse cancel(@PathVariable Long id) {
        return service.cancelOrder(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
