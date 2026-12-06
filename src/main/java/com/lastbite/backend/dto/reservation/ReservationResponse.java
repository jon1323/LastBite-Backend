package com.lastbite.backend.dto.reservation;

import com.lastbite.backend.entity.Reservation;
import com.lastbite.backend.entity.Product;
import com.lastbite.backend.entity.Store;

import com.lastbite.backend.entity.enums.ReservationStatus;
import com.lastbite.backend.entity.enums.PickupStatus;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

public record ReservationResponse(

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

        int unitPrice,

        int totalPrice,

        ReservationStatus status,

        PickupStatus pickupStatus,

        String pickupCode,

        String imageUrl,

        OffsetDateTime deadline,

        OffsetDateTime pickupStartAt,

        OffsetDateTime pickupEndAt,

        OffsetDateTime reservedAt,

        OffsetDateTime cancelledAt,

        OffsetDateTime pickedUpAt,

        OffsetDateTime updatedAt

) {

    public static ReservationResponse from(

            Reservation reservation,

            PickupStatus pickupStatus,

            String pickupCode,

            List<String> imageUrls,

            OffsetDateTime pickedUpAt

    ) {

        Product product =
                reservation.getProduct();

        Store store =
                product.getStore();

        String thumbnail =
                imageUrls == null || imageUrls.isEmpty()
                        ? null
                        : imageUrls.get(0);

        return new ReservationResponse(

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

                reservation.getUnitPrice(),

                reservation.getTotalPrice(),

                reservation.getStatus(),

                pickupStatus,

                pickupCode,

                thumbnail,

                product.getDeadline()
                        .atOffset(ZoneOffset.UTC),

                product.getPickupStartAt()
                        .atOffset(ZoneOffset.UTC),

                product.getPickupEndAt()
                        .atOffset(ZoneOffset.UTC),

                reservation.getReservedAt()
                        .atOffset(ZoneOffset.UTC),

                reservation.getCancelledAt() == null
                        ? null
                        : reservation.getCancelledAt()
                        .atOffset(ZoneOffset.UTC),

                pickedUpAt,

                reservation.getUpdatedAt()
                        .atOffset(ZoneOffset.UTC)
        );
    }
}