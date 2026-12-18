package com.example.orderservice.service;

import com.example.orderservice.dto.CartItemRequest;
import com.example.orderservice.dto.CartItemResponse;
import com.example.orderservice.entity.Cart;
import com.example.orderservice.entity.CartItem;
import com.example.orderservice.repository.CartItemRepository;
import com.example.orderservice.repository.CartRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class CartItemService {

    private final CartItemRepository repository;
    private final CartRepository cartRepository;

    public CartItemService(CartItemRepository repository, CartRepository cartRepository) {
        this.repository = repository;
        this.cartRepository = cartRepository;
    }

    public List<CartItemResponse> getAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public CartItemResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public CartItemResponse create(CartItemRequest request) {
        CartItem item = new CartItem();
        applyRequest(item, request);
        return toResponse(save(item));
    }

    @Transactional
    public CartItemResponse update(Long id, CartItemRequest request) {
        CartItem existing = findEntity(id);
        applyRequest(existing, request);
        return toResponse(save(existing));
    }

    @Transactional
    public void delete(Long id) {
        CartItem entity = findEntity(id);
        repository.delete(entity);
        repository.flush();
    }

    private void applyRequest(CartItem item, CartItemRequest request) {
        item.setCart(findCart(request.cartId()));
        item.setProductId(request.productId());
        item.setQuantity(request.quantity());
        item.setUnitPrice(request.unitPrice());
    }

    private CartItem findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong giỏ: " + id));
    }

    private Cart findCart(Long cartId) {
        return cartRepository.findById(cartId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy giỏ hàng: " + cartId));
    }

    private CartItem save(CartItem entity) {
        try {
            return repository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Sản phẩm này đã có trong giỏ hàng.", exception);
        }
    }

    private CartItemResponse toResponse(CartItem item) {
        return new CartItemResponse(item.getId(), item.getCart().getId(), item.getProductId(),
                item.getQuantity(), item.getUnitPrice());
    }
}
