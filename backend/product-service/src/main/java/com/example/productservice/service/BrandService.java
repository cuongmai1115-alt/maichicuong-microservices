package com.example.productservice.service;

import com.example.productservice.entity.Brand;
import com.example.productservice.dto.BrandRequest;
import com.example.productservice.dto.BrandResponse;
import com.example.productservice.repository.BrandRepository;

import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class BrandService {

    private final BrandRepository repository;

    public BrandService(BrandRepository repository) {
        this.repository = repository;

    }

    public List<BrandResponse> getAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public BrandResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public BrandResponse create(BrandRequest request) {
        Brand brand = new Brand();
        brand.setName(request.name());
        brand.setDescription(request.description());
        return toResponse(save(brand));
    }

    @Transactional
    public BrandResponse update(Long id, BrandRequest request) {
        Brand existing = findEntity(id);
        existing.setName(request.name());
        existing.setDescription(request.description());
        return toResponse(save(existing));
    }

    @Transactional
    public void delete(Long id) {
        Brand entity = findEntity(id);
        try {
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot delete Brand because it is referenced by other data.", exception);
        }
    }

    private Brand save(Brand entity) {
        try {
            return repository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A unique value or relationship conflicts with existing data.", exception);
        }
    }

    private BrandResponse toResponse(Brand brand) {
        return new BrandResponse(brand.getId(), brand.getName(), brand.getDescription());
    }

    private Brand findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Brand not found: " + id));
    }
}
