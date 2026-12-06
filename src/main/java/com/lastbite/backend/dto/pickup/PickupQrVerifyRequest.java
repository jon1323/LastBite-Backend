package com.lastbite.backend.dto.pickup;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PickupQrVerifyRequest(

        @NotBlank(
                message = "QR 인증 토큰은 필수입니다."
        )

        @Pattern(
                regexp = "^[A-Za-z0-9_-]{43}$",
                message = "QR 인증 토큰 형식이 올바르지 않습니다."
        )

        String qrToken

) {

    @Override
    public String toString() {

        return "PickupQrVerifyRequest[qrToken=REDACTED]";
    }
}