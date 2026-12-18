package com.example.productservice.controller;

import com.example.productservice.dto.ProductImageRequest;
import com.example.productservice.dto.ProductImageResponse;
import com.example.productservice.service.ProductImageService;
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
@RequestMapping("/api/product-images")
public class ProductImageController {

    private final ProductImageService service;

    public ProductImageController(ProductImageService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProductImageResponse> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public ProductImageResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    public ResponseEntity<ProductImageResponse> create(@Valid @RequestBody ProductImageRequest request) {
        ProductImageResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/product-images/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public ProductImageResponse update(@PathVariable Long id, @Valid @RequestBody ProductImageRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
