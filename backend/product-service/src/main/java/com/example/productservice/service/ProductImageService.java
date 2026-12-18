package com.example.productservice.service;

import com.example.productservice.dto.ProductImageRequest;
import com.example.productservice.dto.ProductImageResponse;
import com.example.productservice.entity.Product;
import com.example.productservice.entity.ProductImage;
import com.example.productservice.repository.ProductImageRepository;
import com.example.productservice.repository.ProductRepository;
import java.util.List;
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

    public List<ProductImageResponse> getAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public ProductImageResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public ProductImageResponse create(ProductImageRequest request) {
        ProductImage image = new ProductImage();
        applyRequest(image, request);
        return toResponse(repository.saveAndFlush(image));
    }

    @Transactional
    public ProductImageResponse update(Long id, ProductImageRequest request) {
        ProductImage existing = findEntity(id);
        applyRequest(existing, request);
        return toResponse(repository.saveAndFlush(existing));
    }

    @Transactional
    public void delete(Long id) {
        ProductImage entity = findEntity(id);
        repository.delete(entity);
        repository.flush();
    }

    private void applyRequest(ProductImage image, ProductImageRequest request) {
        image.setProduct(findProduct(request.productId()));
        image.setImageUrl(request.imageUrl().trim());
    }

    private ProductImage findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy ảnh sản phẩm: " + id));
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm: " + productId));
    }

    private ProductImageResponse toResponse(ProductImage image) {
        Product product = image.getProduct();
        return new ProductImageResponse(image.getId(), product.getId(), product.getName(), image.getImageUrl());
    }
}
