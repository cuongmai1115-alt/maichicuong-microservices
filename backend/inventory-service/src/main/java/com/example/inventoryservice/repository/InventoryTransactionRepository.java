package com.example.inventoryservice.repository;

import com.example.inventoryservice.entity.InventoryTransaction;
import com.example.inventoryservice.entity.InventoryTransactionType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {

    boolean existsByOrderIdAndType(Long orderId, InventoryTransactionType type);

    Optional<InventoryTransaction> findFirstByOrderIdAndTypeOrderByIdAsc(Long orderId, InventoryTransactionType type);

    List<InventoryTransaction> findAllByOrderIdAndTypeOrderByProductIdAsc(Long orderId, InventoryTransactionType type);

    @Query("""
            select t from InventoryTransaction t
            where (:productId is null or t.productId = :productId)
              and (:orderId is null or t.orderId = :orderId)
              and (:type is null or t.type = :type)
            """)
    Page<InventoryTransaction> search(@Param("productId") Long productId, @Param("orderId") Long orderId,
                                      @Param("type") InventoryTransactionType type, Pageable pageable);
}
