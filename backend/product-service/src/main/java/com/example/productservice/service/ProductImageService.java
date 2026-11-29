package com.example.productservice.service;

import com.example.productservice.entity.ProductImage;
import com.example.productservice.repository.ProductImageRepository;
import com.example.productservice.entity.Product;
import com.example.productservice.repository.ProductRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class ProductImageService {

    private final ProductImageRepository repository;
    private final ProductRepository productRepository;
    public ProductImageService(ProductImageRepository repository, ProductRepository productRepository) {
        this.repository = repository;
        this.productRepository = productRepository;
    }

    public List<ProductImage> getAll() {
        return repository.findAll();
    }

    public ProductImage getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ProductImage not found: " + id));
    }

    @Transactional
    public ProductImage create(ProductImage entity) {
        entity.setId(null);
        entity.setProduct(resolveProduct(entity.getProduct()));
        return save(entity);
    }

    @Transactional
    public ProductImage update(Long id, ProductImage entity) {
        ProductImage existing = getById(id);
        existing.setProduct(resolveProduct(entity.getProduct()));
        existing.setImageUrl(entity.getImageUrl());
        return save(existing);
    }

    @Transactional
    public void delete(Long id) {
        ProductImage entity = getById(id);
        try {
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot delete ProductImage because it is referenced by other data.", exception);
        }
    }

    private ProductImage save(ProductImage entity) {
        try {
            return repository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A unique value or relationship conflicts with existing data.", exception);
        }
    }

    private Product resolveProduct(Product reference) {
        if (reference == null || reference.getId() == null || reference.getId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "product.id must be a positive number.");
        }
        return productRepository.findById(reference.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + reference.getId()));
    }
}
