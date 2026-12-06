package com.lastbite.backend.dto.product;

import com.lastbite.backend.entity.ProductImage;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public record ProductImageResponse(

        Long imageId,

        Long productId,

        String imageUrl,

        int sortOrder,

        OffsetDateTime createdAt

) {

    public static ProductImageResponse from(
            ProductImage productImage,
            String imageUrl
    ) {

        return new ProductImageResponse(
                productImage.getId(),
                productImage.getProduct().getId(),
                imageUrl,
                productImage.getSortOrder(),
                productImage.getCreatedAt()
                        .atOffset(ZoneOffset.UTC)
        );
    }
}