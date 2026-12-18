package com.example.customerservice.service;

import com.example.customerservice.dto.AddressRequest;
import com.example.customerservice.dto.AddressResponse;
import com.example.customerservice.entity.Address;
import com.example.customerservice.entity.Customer;
import com.example.customerservice.repository.AddressRepository;
import com.example.customerservice.repository.CustomerRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class AddressService {

    private final AddressRepository repository;
    private final CustomerRepository customerRepository;

    public AddressService(AddressRepository repository, CustomerRepository customerRepository) {
        this.repository = repository;
        this.customerRepository = customerRepository;
    }

    public List<AddressResponse> getByCustomer(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khách hàng: " + customerId);
        }
        return findByCustomerId(customerId);
    }

    List<AddressResponse> findByCustomerId(Long customerId) {
        return repository.findAllByCustomer_IdOrderByIdAsc(customerId).stream().map(this::toResponse).toList();
    }

    public AddressResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    // Địa chỉ đầu tiên của khách hàng luôn là địa chỉ mặc định
    @Transactional
    public AddressResponse create(Long customerId, AddressRequest request) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khách hàng: " + customerId));
        List<Address> current = repository.findAllByCustomer_IdOrderByIdAsc(customerId);

        Address address = new Address();
        address.setCustomer(customer);
        applyRequest(address, request);
        boolean makeDefault = current.isEmpty() || Boolean.TRUE.equals(request.isDefault());
        address.setIsDefault(makeDefault);
        if (makeDefault) {
            clearDefault(current);
        }
        return toResponse(repository.saveAndFlush(address));
    }

    @Transactional
    public AddressResponse update(Long id, AddressRequest request) {
        Address address = findEntity(id);
        applyRequest(address, request);
        if (Boolean.TRUE.equals(request.isDefault()) && !address.getIsDefault()) {
            clearDefault(repository.findAllByCustomer_IdOrderByIdAsc(address.getCustomer().getId()));
            address.setIsDefault(true);
        }
        return toResponse(repository.saveAndFlush(address));
    }

    @Transactional
    public AddressResponse setDefault(Long id) {
        Address address = findEntity(id);
        clearDefault(repository.findAllByCustomer_IdOrderByIdAsc(address.getCustomer().getId()));
        address.setIsDefault(true);
        return toResponse(repository.saveAndFlush(address));
    }

    // Xóa địa chỉ mặc định thì địa chỉ còn lại đầu tiên trở thành mặc định
    @Transactional
    public void delete(Long id) {
        Address address = findEntity(id);
        Long customerId = address.getCustomer().getId();
        boolean wasDefault = address.getIsDefault();
        repository.delete(address);
        repository.flush();
        if (wasDefault) {
            List<Address> remaining = repository.findAllByCustomer_IdOrderByIdAsc(customerId);
            if (!remaining.isEmpty()) {
                remaining.get(0).setIsDefault(true);
                repository.save(remaining.get(0));
            }
        }
    }

    private void clearDefault(List<Address> addresses) {
        for (Address item : addresses) {
            if (item.getIsDefault()) {
                item.setIsDefault(false);
                repository.save(item);
            }
        }
    }

    private void applyRequest(Address address, AddressRequest request) {
        address.setReceiverName(request.receiverName().trim());
        address.setReceiverPhone(request.receiverPhone().trim());
        address.setAddressLine(request.addressLine().trim());
    }

    private Address findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy địa chỉ: " + id));
    }

    private AddressResponse toResponse(Address address) {
        return new AddressResponse(address.getId(), address.getCustomer().getId(), address.getReceiverName(),
                address.getReceiverPhone(), address.getAddressLine(), address.getIsDefault());
    }
}
