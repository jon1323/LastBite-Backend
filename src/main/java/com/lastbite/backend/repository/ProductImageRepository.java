package com.lastbite.backend.repository;

import com.lastbite.backend.entity.ProductImage;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductImageRepository
        extends JpaRepository<ProductImage, Long> {

    // 상품별 전체 이미지 조회
    List<ProductImage> findByProduct_IdOrderBySortOrderAsc(
            Long productId
    );

    // 상품 대표 이미지 조회
    Optional<ProductImage>
    findFirstByProduct_IdOrderBySortOrderAsc(
            Long productId
    );

    // Object Key로 이미지 조회
    Optional<ProductImage> findByObjectKey(
            String objectKey
    );

    // 상품 이미지 개수 조회
    long countByProduct_Id(
            Long productId
    );

    // 특정 상품에 속한 이미지 조회
    Optional<ProductImage> findByIdAndProduct_Id(
            Long imageId,
            Long productId
    );

    // 마지막 정렬 순서의 이미지 조회
    Optional<ProductImage>
    findFirstByProduct_IdOrderBySortOrderDesc(
            Long productId
    );
}