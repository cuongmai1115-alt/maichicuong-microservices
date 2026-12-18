package com.example.customerservice.controller;

import com.example.customerservice.dto.AddressRequest;
import com.example.customerservice.dto.AddressResponse;
import com.example.customerservice.service.AddressService;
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
@RequestMapping("/api")
public class AddressController {

    private final AddressService service;

    public AddressController(AddressService service) {
        this.service = service;
    }

    @GetMapping("/customers/{customerId}/addresses")
    public List<AddressResponse> getByCustomer(@PathVariable Long customerId) {
        return service.getByCustomer(customerId);
    }

    @PostMapping("/customers/{customerId}/addresses")
    public ResponseEntity<AddressResponse> create(@PathVariable Long customerId,
                                                  @Valid @RequestBody AddressRequest request) {
        AddressResponse created = service.create(customerId, request);
        return ResponseEntity.created(URI.create("/api/addresses/" + created.id())).body(created);
    }

    @GetMapping("/addresses/{id}")
    public AddressResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/addresses/{id}")
    public AddressResponse update(@PathVariable Long id, @Valid @RequestBody AddressRequest request) {
        return service.update(id, request);
    }

    // Chọn địa chỉ mặc định
    @PutMapping("/addresses/{id}/default")
    public AddressResponse setDefault(@PathVariable Long id) {
        return service.setDefault(id);
    }

    @DeleteMapping("/addresses/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
