package com.lastbite.backend.dto.pickup;

import com.lastbite.backend.entity.Pickup;
import com.lastbite.backend.entity.Reservation;
import com.lastbite.backend.entity.Product;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public record PickupQrVerifyResponse(

        boolean verified,

        Long pickupId,

        Long reservationId,

        String reservationNumber,

        String memberName,

        String productName,

        String storeName,

        int quantity,

        int totalPrice,

        OffsetDateTime pickupStartAt,

        OffsetDateTime pickupEndAt,

        OffsetDateTime qrExpiresAt,

        String message

) {

    public static PickupQrVerifyResponse from(
            Pickup pickup
    ) {

        Reservation reservation =
                pickup.getReservation();

        Product product =
                reservation.getProduct();

        return new PickupQrVerifyResponse(

                true,

                pickup.getId(),

                reservation.getId(),

                reservation.getReservationNumber(),

                reservation.getMember().getName(),

                product.getName(),

                product.getStore().getName(),

                reservation.getQuantity(),

                reservation.getTotalPrice(),

                product.getPickupStartAt()
                        .atOffset(ZoneOffset.UTC),

                product.getPickupEndAt()
                        .atOffset(ZoneOffset.UTC),

                pickup.getQrExpiresAt()
                        .atOffset(ZoneOffset.UTC),

                "QR 코드 인증에 성공했습니다."
        );
    }
}