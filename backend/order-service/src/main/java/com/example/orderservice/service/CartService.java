package com.example.orderservice.service;

import com.example.orderservice.dto.CartRequest;
import com.example.orderservice.dto.CartResponse;
import com.example.orderservice.entity.Cart;
import com.example.orderservice.repository.CartRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class CartService {

    private final CartRepository repository;

    public CartService(CartRepository repository) {
        this.repository = repository;
    }

    public List<CartResponse> getAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public CartResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public CartResponse create(CartRequest request) {
        Cart cart = new Cart();
        cart.setCustomerId(request.customerId());
        cart.setCreatedAt(LocalDateTime.now());
        return toResponse(save(cart));
    }

    @Transactional
    public CartResponse update(Long id, CartRequest request) {
        Cart existing = findEntity(id);
        existing.setCustomerId(request.customerId());
        return toResponse(save(existing));
    }

    @Transactional
    public void delete(Long id) {
        Cart entity = findEntity(id);
        try {
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xóa giỏ hàng vì vẫn còn sản phẩm trong giỏ.", exception);
        }
    }

    private Cart findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy giỏ hàng: " + id));
    }

    private Cart save(Cart entity) {
        try {
            return repository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Dữ liệu giỏ hàng bị trùng hoặc không hợp lệ.", exception);
        }
    }

    private CartResponse toResponse(Cart cart) {
        return new CartResponse(cart.getId(), cart.getCustomerId(), cart.getCreatedAt());
    }
}
