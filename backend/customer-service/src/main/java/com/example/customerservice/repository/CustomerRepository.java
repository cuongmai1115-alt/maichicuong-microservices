package com.example.customerservice.repository;

import com.example.customerservice.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    // Tìm theo tên, số điện thoại hoặc email; lọc theo trạng thái hoạt động
    @Query("""
            select c from Customer c
            where (:keyword is null
                   or lower(c.fullName) like lower(concat('%', :keyword, '%'))
                   or c.phone like concat('%', :keyword, '%')
                   or lower(c.email) like lower(concat('%', :keyword, '%')))
              and (:active is null or c.active = :active)
            """)
    Page<Customer> search(@Param("keyword") String keyword, @Param("active") Boolean active, Pageable pageable);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
