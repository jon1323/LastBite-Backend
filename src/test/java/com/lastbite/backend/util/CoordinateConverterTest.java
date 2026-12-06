package com.lastbite.backend.util;

import com.lastbite.backend.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CoordinateConverterTest {

    private final CoordinateConverter converter =
            new CoordinateConverter();

    @Test
    void rejectInvalidCoordinate() {

        assertThrows(
                BusinessException.class,
                () -> converter.convert(
                        null,
                        "invalid",
                        "invalid",
                        "EPSG:4326"
                )
        );
    }

    @Test
    void rejectInvalidCrs() {

        assertThrows(
                BusinessException.class,
                () -> converter.convert(
                        null,
                        "0",
                        "0",
                        "INVALID_CRS"
                )
        );
    }
}