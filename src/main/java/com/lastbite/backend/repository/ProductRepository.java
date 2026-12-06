package com.lastbite.backend.repository;

import com.lastbite.backend.entity.Product;
import com.lastbite.backend.entity.enums.ProductStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository
        extends JpaRepository<Product, Long> {

    // ==============================
    // 매장 및 판매자별 상품 조회
    // ==============================

    List<Product> findByStore_IdOrderByCreatedAtDesc(
            Long storeId
    );

    List<Product> findByStore_Member_IdOrderByCreatedAtDesc(
            Long memberId
    );

    Optional<Product> findByIdAndStore_Member_Id(
            Long productId,
            Long memberId
    );


    // ==============================
    // 카테고리 및 상품명 조회
    // ==============================

    List<Product> findByCategory_Id(
            Long categoryId
    );

    List<Product> findByNameContainingIgnoreCase(
            String keyword
    );


    // ==============================
    // 상품 상태별 조회
    // ==============================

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

    List<Product> findByStatusInAndDeadlineLessThanEqual(
            Collection<ProductStatus> statuses,
            LocalDateTime now
    );


    // ==============================
    // 매장별 판매 가능 상품 조회
    // ==============================

    List<Product>
    findByStore_IdAndStatusAndStockGreaterThanAndDeadlineAfterOrderByCreatedAtDesc(
            Long storeId,
            ProductStatus status,
            int stock,
            LocalDateTime now
    );


    // ==============================
    // 상품 동시성 제어
    // ==============================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM Product p
            WHERE p.id = :id
            """)
    Optional<Product> findByIdForUpdate(
            @Param("id") Long id
    );
}