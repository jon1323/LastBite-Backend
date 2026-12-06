package com.lastbite.backend.dto.store;

import com.lastbite.backend.entity.Store;
import com.lastbite.backend.entity.enums.StoreStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StoreResponse(

        Long storeId,
        String name,
        String description,
        String address,
        String detailAddress,
        BigDecimal latitude,
        BigDecimal longitude,
        String phone,
        StoreStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {

    public static StoreResponse from(Store store) {

        return new StoreResponse(
                store.getId(),
                store.getName(),
                store.getDescription(),
                store.getAddress(),
                store.getDetailAddress(),
                store.getLatitude(),
                store.getLongitude(),
                store.getPhone(),
                store.getStatus(),
                store.getCreatedAt(),
                store.getUpdatedAt()
        );
    }
}