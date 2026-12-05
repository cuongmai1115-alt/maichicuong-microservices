package com.example.productservice.service;

import com.example.productservice.entity.Product;
import com.example.productservice.dto.ProductResponse;
import com.example.productservice.exception.ResourceNotFoundException;
import com.example.productservice.repository.ProductRepository;
import com.example.productservice.entity.Category;
import com.example.productservice.repository.CategoryRepository;
import com.example.productservice.entity.Brand;
import com.example.productservice.repository.BrandRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository repository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    public ProductService(ProductRepository repository, CategoryRepository categoryRepository, BrandRepository brandRepository) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getPrice()
        );
    }

    public List<ProductResponse> getAll() {
        return repository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public ProductResponse getById(Long id) {
        return toResponse(findProductEntity(id));
    }

    private Product findProductEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm: " + id));
    }

    @Transactional
    public Product create(Product entity) {
        entity.setId(null);
        entity.setCategory(resolveCategory(entity.getCategory()));
        entity.setBrand(resolveBrand(entity.getBrand()));
        return save(entity);
    }

    @Transactional
    public Product update(Long id, Product entity) {
        Product existing = findProductEntity(id);
        existing.setSku(entity.getSku());
        existing.setName(entity.getName());
        existing.setDescription(entity.getDescription());
        existing.setPrice(entity.getPrice());
        existing.setQuantity(entity.getQuantity());
        existing.setCategory(resolveCategory(entity.getCategory()));
        existing.setBrand(resolveBrand(entity.getBrand()));
        return save(existing);
    }

    @Transactional
    public void delete(Long id) {
        Product entity = findProductEntity(id);
        try {
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot delete Product because it is referenced by other data.", exception);
        }
    }

    private Product save(Product entity) {
        try {
            return repository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A unique value or relationship conflicts with existing data.", exception);
        }
    }

    private Category resolveCategory(Category reference) {
        if (reference == null || reference.getId() == null || reference.getId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "category.id must be a positive number.");
        }
        return categoryRepository.findById(reference.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found: " + reference.getId()));
    }

    private Brand resolveBrand(Brand reference) {
        if (reference == null || reference.getId() == null || reference.getId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "brand.id must be a positive number.");
        }
        return brandRepository.findById(reference.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Brand not found: " + reference.getId()));
    }
}
