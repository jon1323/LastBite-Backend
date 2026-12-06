package com.lastbite.backend.repository;

import com.lastbite.backend.entity.Product;
import com.lastbite.backend.entity.enums.ProductStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProductRepository
        extends JpaRepository<Product, Long> {

    List<Product> findByStore_IdOrderByCreatedAtDesc(
            Long storeId
    );

    List<Product> findByCategory_Id(
            Long categoryId
    );

    List<Product> findByStatus(
            ProductStatus status
    );

    List<Product> findByStatusAndStockGreaterThanAndDeadlineAfter(
            ProductStatus status,
            int stock,
            LocalDateTime now
    );

    List<Product> findByStatusAndDeadlineLessThanEqual(
            ProductStatus status,
            LocalDateTime now
    );

    List<Product> findByNameContainingIgnoreCase(
            String keyword
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(
            @Param("id") Long id
    );
}