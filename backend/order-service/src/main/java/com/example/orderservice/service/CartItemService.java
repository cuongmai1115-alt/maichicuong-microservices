package com.example.orderservice.service;

import com.example.orderservice.entity.CartItem;
import com.example.orderservice.repository.CartItemRepository;
import com.example.orderservice.entity.Cart;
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

    public List<CartItem> getAll() {
        return repository.findAll();
    }

    public CartItem getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "CartItem not found: " + id));
    }

    @Transactional
    public CartItem create(CartItem entity) {
        entity.setId(null);
        entity.setCart(resolveCart(entity.getCart()));
        return save(entity);
    }

    @Transactional
    public CartItem update(Long id, CartItem entity) {
        CartItem existing = getById(id);
        existing.setCart(resolveCart(entity.getCart()));
        existing.setProductId(entity.getProductId());
        existing.setQuantity(entity.getQuantity());
        existing.setUnitPrice(entity.getUnitPrice());
        return save(existing);
    }

    @Transactional
    public void delete(Long id) {
        CartItem entity = getById(id);
        try {
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot delete CartItem because it is referenced by other data.", exception);
        }
    }

    private CartItem save(CartItem entity) {
        try {
            return repository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A unique value or relationship conflicts with existing data.", exception);
        }
    }

    private Cart resolveCart(Cart reference) {
        if (reference == null || reference.getId() == null || reference.getId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cart.id must be a positive number.");
        }
        return cartRepository.findById(reference.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart not found: " + reference.getId()));
    }
}
