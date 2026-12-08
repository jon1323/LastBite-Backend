package com.lastbite.backend.repository;

import com.lastbite.backend.entity.Product;

import com.lastbite.backend.entity.enums.ProductStatus;
import com.lastbite.backend.entity.enums.StoreStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository
        extends JpaRepository<Product, Long> {


    // ==============================
    // 기존 상품 조회
    // ==============================

    List<Product> findByStore_IdOrderByCreatedAtDesc(
            Long storeId
    );

    List<Product>
    findByStore_Member_IdOrderByCreatedAtDesc(
            Long memberId
    );

    Optional<Product> findByIdAndStore_Member_Id(
            Long productId,
            Long memberId
    );

    List<Product> findByCategory_Id(
            Long categoryId
    );

    List<Product> findByNameContainingIgnoreCase(
            String name
    );

    List<Product> findByStatus(
            ProductStatus status
    );

    List<Product>
    findByStatusAndStockGreaterThanAndDeadlineAfter(
            ProductStatus status,
            int stock,
            LocalDateTime deadline
    );

    List<Product>
    findByStatusAndDeadlineLessThanEqual(
            ProductStatus status,
            LocalDateTime deadline
    );

    List<Product>
    findByStatusInAndDeadlineLessThanEqual(
            Collection<ProductStatus> statuses,
            LocalDateTime deadline
    );

    List<Product>
    findByStore_IdAndStatusAndStockGreaterThanAndDeadlineAfterOrderByCreatedAtDesc(
            Long storeId,
            ProductStatus status,
            int stock,
            LocalDateTime deadline
    );


    // ==============================
    // 상품 비관적 잠금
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


    // ==============================
    // 판매 마감 대상 상품 ID 조회
    // ==============================

    @Query("""
        SELECT p.id
        FROM Product p
        WHERE p.status IN :statuses
          AND p.deadline <= :now
        ORDER BY p.id ASC
        """)
    List<Long> findExpiredProductIds(

            @Param("statuses")
            Collection<ProductStatus> statuses,

            @Param("now")
            LocalDateTime now
    );

    // ==============================
    // 위치 제한 없는 상품 검색
    // ==============================

    @Query("""
            SELECT p
            FROM Product p
            JOIN FETCH p.store s
            JOIN FETCH p.category c
            WHERE p.status = :productStatus
              AND p.stock > 0
              AND p.deadline > :now
              AND s.status = :storeStatus
              AND c.active = true
              AND (
                  :category IS NULL
                  OR c.name = :category
              )
              AND (
                  :keyword IS NULL
                  OR LOWER(p.name) LIKE
                     LOWER(CONCAT('%', :keyword, '%'))
                  OR LOWER(s.name) LIKE
                     LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    List<Product> searchAvailableProducts(

            @Param("productStatus")
            ProductStatus productStatus,

            @Param("storeStatus")
            StoreStatus storeStatus,

            @Param("now")
            LocalDateTime now,

            @Param("category")
            String category,

            @Param("keyword")
            String keyword
    );


    // ==============================
    // 위치 기반 상품 검색
    // ==============================

    @Query("""
            SELECT p
            FROM Product p
            JOIN FETCH p.store s
            JOIN FETCH p.category c
            WHERE p.status = :productStatus
              AND p.stock > 0
              AND p.deadline > :now
              AND s.status = :storeStatus
              AND c.active = true
              AND s.latitude BETWEEN
                  :minLatitude AND :maxLatitude
              AND (
                  (
                      :crossesDateLine = false
                      AND s.longitude BETWEEN
                          :minLongitude AND :maxLongitude
                  )
                  OR (
                      :crossesDateLine = true
                      AND (
                          s.longitude >= :minLongitude
                          OR s.longitude <= :maxLongitude
                      )
                  )
              )
              AND (
                  :category IS NULL
                  OR c.name = :category
              )
              AND (
                  :keyword IS NULL
                  OR LOWER(p.name) LIKE
                     LOWER(CONCAT('%', :keyword, '%'))
                  OR LOWER(s.name) LIKE
                     LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    List<Product> searchNearbyAvailableProducts(

            @Param("productStatus")
            ProductStatus productStatus,

            @Param("storeStatus")
            StoreStatus storeStatus,

            @Param("now")
            LocalDateTime now,

            @Param("category")
            String category,

            @Param("keyword")
            String keyword,

            @Param("minLatitude")
            BigDecimal minLatitude,

            @Param("maxLatitude")
            BigDecimal maxLatitude,

            @Param("minLongitude")
            BigDecimal minLongitude,

            @Param("maxLongitude")
            BigDecimal maxLongitude,

            @Param("crossesDateLine")
            boolean crossesDateLine
    );
    @Query("""
            SELECT p.store.id, COUNT(p.id), SUM(p.stock)
            FROM Product p JOIN p.category c
            WHERE p.store.id IN :storeIds
              AND p.store.status = :storeStatus
              AND p.status = :productStatus
              AND p.stock > 0 AND p.deadline > :now AND c.active = true
            GROUP BY p.store.id
            """)
    List<Object[]> summarizeMapStock(
            @Param("storeIds") Collection<Long> storeIds,
            @Param("storeStatus") StoreStatus storeStatus,
            @Param("productStatus") ProductStatus productStatus,
            @Param("now") LocalDateTime now);

}
