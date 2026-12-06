package com.lastbite.backend.repository;

import com.lastbite.backend.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductImageRepository
        extends JpaRepository<ProductImage, Long> {

    List<ProductImage> findByProduct_IdOrderBySortOrderAsc(
            Long productId
    );

    Optional<ProductImage> findFirstByProduct_IdOrderBySortOrderAsc(
            Long productId
    );

    Optional<ProductImage> findByObjectKey(
            String objectKey
    );

    long countByProduct_Id(Long productId);
}