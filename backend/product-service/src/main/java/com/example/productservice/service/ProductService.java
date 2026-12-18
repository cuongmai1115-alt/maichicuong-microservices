package com.example.productservice.service;

import com.example.productservice.entity.Product;
import com.example.productservice.dto.BrandResponse;
import com.example.productservice.dto.CategoryResponse;
import com.example.productservice.dto.IdReferenceRequest;
import com.example.productservice.dto.ProductRequest;
import com.example.productservice.dto.ProductResponse;
import com.example.productservice.exception.ResourceNotFoundException;
import com.example.productservice.repository.ProductRepository;
import com.example.productservice.entity.Category;
import com.example.productservice.repository.CategoryRepository;
import com.example.productservice.entity.Brand;
import com.example.productservice.repository.BrandRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getQuantity(),
                new CategoryResponse(product.getCategory().getId(), product.getCategory().getName(),
                        product.getCategory().getDescription()),
                new BrandResponse(product.getBrand().getId(), product.getBrand().getName(),
                        product.getBrand().getDescription())
        );
    }

    public List<ProductResponse> getAll() {
        return repository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public Page<ProductResponse> search(String keyword, Long categoryId, Long brandId, Pageable pageable) {
        String cleanKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return repository.search(cleanKeyword, categoryId, brandId, pageable).map(this::toResponse);
    }

    public ProductResponse getById(Long id) {
        return toResponse(findProductEntity(id));
    }

    private Product findProductEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm: " + id));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        applyRequest(product, request);
        return toResponse(save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product existing = findProductEntity(id);
        applyRequest(existing, request);
        return toResponse(save(existing));
    }

    @Transactional
    public void delete(Long id) {
        Product entity = findProductEntity(id);
        try {
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xóa sản phẩm vì đang được dữ liệu khác sử dụng", exception);
        }
    }

    private Product save(Product entity) {
        try {
            return repository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Dữ liệu bị trùng hoặc quan hệ không hợp lệ", exception);
        }
    }

    private void applyRequest(Product product, ProductRequest request) {
        product.setSku(request.sku());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setQuantity(request.quantity());
        product.setCategory(resolveCategory(request.category()));
        product.setBrand(resolveBrand(request.brand()));
    }

    private Category resolveCategory(IdReferenceRequest reference) {
        if (reference == null || reference.id() == null || reference.id() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã loại sản phẩm phải lớn hơn 0");
        }
        return categoryRepository.findById(reference.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy loại sản phẩm: " + reference.id()));
    }

    private Brand resolveBrand(IdReferenceRequest reference) {
        if (reference == null || reference.id() == null || reference.id() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã thương hiệu phải lớn hơn 0");
        }
        return brandRepository.findById(reference.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy thương hiệu: " + reference.id()));
    }
}
