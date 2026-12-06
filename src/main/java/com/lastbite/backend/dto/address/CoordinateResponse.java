package com.lastbite.backend.dto.address;

import java.math.BigDecimal;

public record CoordinateResponse(

        String buildingCode,

        BigDecimal latitude,

        BigDecimal longitude

) {
}