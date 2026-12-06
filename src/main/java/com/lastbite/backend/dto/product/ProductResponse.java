package com.lastbite.backend.dto.product;

import com.lastbite.backend.entity.Product;
import com.lastbite.backend.entity.enums.ProductStatus;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

public record ProductResponse(

        Long id,

        Long storeId,

        String storeName,

        Long categoryId,

        String category,

        String name,

        String description,

        int originalPrice,

        int discountPrice,

        int discountRate,

        int stock,

        OffsetDateTime deadline,

        OffsetDateTime pickupStartAt,

        OffsetDateTime pickupEndAt,

        ProductStatus status,

        String imageUrl,

        List<String> imageUrls,

        Double distanceKm,

        OffsetDateTime createdAt,

        OffsetDateTime updatedAt

) {

    // ==============================
    // 기존 상품 응답 생성
    // ==============================

    public static ProductResponse from(
            Product product,
            List<String> imageUrls
    ) {

        return from(
                product,
                imageUrls,
                null
        );
    }


    // ==============================
    // 거리 정보를 포함한 상품 응답 생성
    // ==============================

    public static ProductResponse from(
            Product product,
            List<String> imageUrls,
            Double distanceKm
    ) {

        List<String> urls = imageUrls == null
                ? List.of()
                : List.copyOf(imageUrls);

        String thumbnail = urls.isEmpty()
                ? null
                : urls.get(0);

        return new ProductResponse(

                product.getId(),

                product.getStore().getId(),

                product.getStore().getName(),

                product.getCategory().getId(),

                product.getCategory().getName(),

                product.getName(),

                product.getDescription(),

                product.getOriginalPrice(),

                product.getDiscountPrice(),

                product.getDiscountRate(),

                product.getStock(),

                product.getDeadline()
                        .atOffset(ZoneOffset.UTC),

                product.getPickupStartAt()
                        .atOffset(ZoneOffset.UTC),

                product.getPickupEndAt()
                        .atOffset(ZoneOffset.UTC),

                product.getStatus(),

                thumbnail,

                urls,

                distanceKm,

                product.getCreatedAt()
                        .atOffset(ZoneOffset.UTC),

                product.getUpdatedAt()
                        .atOffset(ZoneOffset.UTC)
        );
    }
}