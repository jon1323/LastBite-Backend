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

        OffsetDateTime createdAt,

        OffsetDateTime updatedAt

) {

    public static ProductResponse from(
            Product product,
            List<String> imageUrls
    ) {

        List<String> images = imageUrls == null
                ? List.of()
                : List.copyOf(imageUrls);

        String thumbnail = images.isEmpty()
                ? null
                : images.get(0);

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
                product.getDeadline().atOffset(ZoneOffset.UTC),
                product.getPickupStartAt().atOffset(ZoneOffset.UTC),
                product.getPickupEndAt().atOffset(ZoneOffset.UTC),
                product.getStatus(),
                thumbnail,
                images,
                product.getCreatedAt().atOffset(ZoneOffset.UTC),
                product.getUpdatedAt().atOffset(ZoneOffset.UTC)
        );
    }
}