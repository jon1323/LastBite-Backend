package com.lastbite.backend.dto.pickup;

import com.lastbite.backend.entity.Pickup;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public record PickupQrResponse(

        Long pickupId,

        Long reservationId,

        String reservationNumber,

        String qrToken,

        OffsetDateTime issuedAt,

        OffsetDateTime expiresAt

) {

    public static PickupQrResponse from(
            Pickup pickup,
            String qrToken
    ) {

        return new PickupQrResponse(

                pickup.getId(),

                pickup.getReservation().getId(),

                pickup.getReservation()
                        .getReservationNumber(),

                qrToken,

                pickup.getQrIssuedAt()
                        .atOffset(ZoneOffset.UTC),

                pickup.getQrExpiresAt()
                        .atOffset(ZoneOffset.UTC)
        );
    }

    @Override
    public String toString() {

        return "PickupQrResponse[reservationId="
                + reservationId
                + ", qrToken=REDACTED]";
    }
}