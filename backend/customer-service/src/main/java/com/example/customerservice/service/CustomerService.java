package com.example.customerservice.service;

import com.example.customerservice.dto.AddressResponse;
import com.example.customerservice.dto.CustomerRequest;
import com.example.customerservice.dto.CustomerResponse;
import com.example.customerservice.dto.PageResponse;
import com.example.customerservice.entity.Customer;
import com.example.customerservice.repository.AddressRepository;
import com.example.customerservice.repository.CustomerRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private static final Logger log = LoggerFactory.getLogger(CustomerService.class);

    private final CustomerRepository repository;
    private final AddressRepository addressRepository;
    private final AddressService addressService;

    public CustomerService(CustomerRepository repository, AddressRepository addressRepository,
                           AddressService addressService) {
        this.repository = repository;
        this.addressRepository = addressRepository;
        this.addressService = addressService;
    }

    // Danh sách có tìm kiếm, lọc theo trạng thái và phân trang
    public PageResponse<CustomerResponse> search(String keyword, Boolean active, int page, int size) {
        String cleanKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.of(repository.search(cleanKeyword, active, pageable).map(this::toResponse));
    }

    public CustomerResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        String phone = request.phone().trim();
        String email = normalizeEmail(request.email());
        if (repository.existsByPhone(phone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số điện thoại đã được sử dụng");
        }
        if (email != null && repository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email đã được sử dụng");
        }
        Customer customer = new Customer();
        applyRequest(customer, request, phone, email);
        Customer saved = repository.saveAndFlush(customer);
        log.info("Tạo khách hàng {}", saved.getId());
        return toResponse(saved);
    }

    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer existing = findEntity(id);
        String phone = request.phone().trim();
        String email = normalizeEmail(request.email());
        if (repository.existsByPhoneAndIdNot(phone, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số điện thoại đã được sử dụng");
        }
        if (email != null && repository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email đã được sử dụng");
        }
        applyRequest(existing, request, phone, email);
        return toResponse(repository.saveAndFlush(existing));
    }

    // Xóa khách hàng cùng toàn bộ địa chỉ của khách hàng đó
    @Transactional
    public void delete(Long id) {
        Customer customer = findEntity(id);
        addressRepository.deleteAll(addressRepository.findAllByCustomer_IdOrderByIdAsc(id));
        repository.delete(customer);
        log.info("Xóa khách hàng {}", id);
    }

    Customer findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khách hàng: " + id));
    }

    private void applyRequest(Customer customer, CustomerRequest request, String phone, String email) {
        customer.setFullName(request.fullName().trim());
        customer.setPhone(phone);
        customer.setEmail(email);
        customer.setActive(request.active() == null || request.active());
    }

    private String normalizeEmail(String email) {
        return (email == null || email.isBlank()) ? null : email.trim().toLowerCase();
    }

    private CustomerResponse toResponse(Customer customer) {
        List<AddressResponse> addresses = addressService.findByCustomerId(customer.getId());
        return new CustomerResponse(customer.getId(), customer.getFullName(), customer.getPhone(),
                customer.getEmail(), customer.getActive(), customer.getCreatedAt(), addresses);
    }
}
