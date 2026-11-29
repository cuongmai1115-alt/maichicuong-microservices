package com.example.productservice.service;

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
public class BrandService {

    private final BrandRepository repository;

    public BrandService(BrandRepository repository) {
        this.repository = repository;

    }

    public List<Brand> getAll() {
        return repository.findAll();
    }

    public Brand getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Brand not found: " + id));
    }

    @Transactional
    public Brand create(Brand entity) {
        entity.setId(null);
        return save(entity);
    }

    @Transactional
    public Brand update(Long id, Brand entity) {
        Brand existing = getById(id);
        existing.setName(entity.getName());
        existing.setDescription(entity.getDescription());
        return save(existing);
    }

    @Transactional
    public void delete(Long id) {
        Brand entity = getById(id);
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
}
