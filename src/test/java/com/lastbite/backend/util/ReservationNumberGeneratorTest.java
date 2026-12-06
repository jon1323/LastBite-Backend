package com.lastbite.backend.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReservationNumberGeneratorTest {

    @Test
    void reservationNumberHasValidFormat() {

        String number =
                ReservationNumberGenerator.generate();

        assertTrue(
                number.matches(
                        "LB-[0-9]{8}-[A-F0-9]{12}"
                )
        );
    }

    @Test
    void reservationNumberHasCorrectLength() {

        String number =
                ReservationNumberGenerator.generate();

        assertEquals(24, number.length());
    }

    @Test
    void reservationNumberIsNotNull() {

        assertNotNull(
                ReservationNumberGenerator.generate()
        );
    }
}