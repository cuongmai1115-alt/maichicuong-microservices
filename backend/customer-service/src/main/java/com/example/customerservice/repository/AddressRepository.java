package com.example.customerservice.repository;

import com.example.customerservice.entity.Address;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressRepository extends JpaRepository<Address, Long> {

    List<Address> findAllByCustomer_IdOrderByIdAsc(Long customerId);
}
