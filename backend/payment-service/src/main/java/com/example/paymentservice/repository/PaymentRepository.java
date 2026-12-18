package com.example.paymentservice.repository;

import com.example.paymentservice.entity.Payment;
import com.example.paymentservice.entity.PaymentMethod;
import com.example.paymentservice.entity.PaymentStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") Long id);

    // Lọc theo mã đơn, trạng thái, phương thức; tìm theo mã giao dịch
    @Query("""
            select p from Payment p
            where (:orderId is null or p.orderId = :orderId)
              and (:status is null or p.status = :status)
              and (:method is null or p.method = :method)
              and (:keyword is null or lower(p.transactionCode) like lower(concat('%', :keyword, '%')))
            """)
    Page<Payment> search(@Param("orderId") Long orderId, @Param("status") PaymentStatus status,
                         @Param("method") PaymentMethod method, @Param("keyword") String keyword, Pageable pageable);

    List<Payment> findAllByOrderIdOrderByIdDesc(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.orderId = :orderId and p.status in :statuses order by p.id")
    List<Payment> findActiveByOrderIdForUpdate(@Param("orderId") Long orderId,
                                               @Param("statuses") Collection<PaymentStatus> statuses);

    boolean existsByOrderIdAndStatusIn(Long orderId, Collection<PaymentStatus> statuses);
}
