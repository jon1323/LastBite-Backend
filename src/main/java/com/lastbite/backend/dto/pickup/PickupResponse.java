package com.lastbite.backend.dto.pickup;

import com.lastbite.backend.entity.Pickup;
import com.lastbite.backend.entity.Reservation;
import com.lastbite.backend.entity.Product;
import com.lastbite.backend.entity.Store;

import com.lastbite.backend.entity.enums.PickupStatus;
import com.lastbite.backend.entity.enums.ReservationStatus;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public record PickupResponse(

        Long pickupId,

        Long reservationId,
        String reservationNumber,

        Long memberId,
        String memberName,

        Long productId,
        String productName,

        Long storeId,
        String storeName,
        String storeAddress,
        String storeDetailAddress,
        String storePhone,

        int quantity,
        int totalPrice,

        ReservationStatus reservationStatus,
        PickupStatus pickupStatus,

        OffsetDateTime pickupStartAt,
        OffsetDateTime pickupEndAt,

        OffsetDateTime qrIssuedAt,
        OffsetDateTime qrExpiresAt,

        boolean qrValid,
        boolean pickupAvailable,

        OffsetDateTime pickedUpAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt

) {

    public static PickupResponse from(Pickup pickup) {

        Reservation reservation =
                pickup.getReservation();

        Product product =
                reservation.getProduct();

        Store store =
                product.getStore();

        return new PickupResponse(

                pickup.getId(),

                reservation.getId(),
                reservation.getReservationNumber(),

                reservation.getMember().getId(),
                reservation.getMember().getName(),

                product.getId(),
                product.getName(),

                store.getId(),
                store.getName(),
                store.getAddress(),
                store.getDetailAddress(),
                store.getPhone(),

                reservation.getQuantity(),
                reservation.getTotalPrice(),

                reservation.getStatus(),
                pickup.getStatus(),

                product.getPickupStartAt()
                        .atOffset(ZoneOffset.UTC),

                product.getPickupEndAt()
                        .atOffset(ZoneOffset.UTC),

                pickup.getQrIssuedAt() == null
                        ? null
                        : pickup.getQrIssuedAt()
                        .atOffset(ZoneOffset.UTC),

                pickup.getQrExpiresAt() == null
                        ? null
                        : pickup.getQrExpiresAt()
                        .atOffset(ZoneOffset.UTC),

                pickup.hasValidQrToken(),
                pickup.canPickup(),

                pickup.getPickedUpAt() == null
                        ? null
                        : pickup.getPickedUpAt()
                        .atOffset(ZoneOffset.UTC),

                pickup.getCreatedAt()
                        .atOffset(ZoneOffset.UTC),

                pickup.getUpdatedAt()
                        .atOffset(ZoneOffset.UTC)
        );
    }
}