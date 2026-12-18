package com.example.inventoryservice.repository;

import com.example.inventoryservice.entity.Inventory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByProductId(Long productId);

    // Dùng cú pháp khóa dòng chung cho MySQL và MariaDB trong XAMPP.
    @Query(value = "select * from inventory where product_id = :productId for update", nativeQuery = true)
    Optional<Inventory> findByProductIdForUpdate(@Param("productId") Long productId);

    @Query("""
            select i from Inventory i
            where (:productId is null or i.productId = :productId)
              and (:lowStock is null
                   or (:lowStock = true and (i.stockQuantity - i.reservedQuantity) <= :threshold)
                   or (:lowStock = false and (i.stockQuantity - i.reservedQuantity) > :threshold))
            """)
    Page<Inventory> search(@Param("productId") Long productId, @Param("lowStock") Boolean lowStock,
                           @Param("threshold") int threshold, Pageable pageable);

    @Query("select i from Inventory i where (i.stockQuantity - i.reservedQuantity) <= :threshold order by i.productId asc")
    List<Inventory> findLowStock(@Param("threshold") int threshold);
}
