package com.lastbite.backend.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PickupCodeGeneratorTest {

    @Test
    void generatedCodeHasSixDigits() {

        String code =
                PickupCodeGenerator.generate();

        assertEquals(6, code.length());

        assertTrue(code.matches("[0-9]{6}"));
    }

    @Test
    void generatedCodesHaveValidFormat() {

        for (int i = 0; i < 1000; i++) {

            String code =
                    PickupCodeGenerator.generate();

            assertTrue(
                    PickupCodeGenerator.isValidFormat(code)
            );
        }
    }

    @Test
    void leadingZeroIsAllowed() {

        assertTrue(
                PickupCodeGenerator.isValidFormat("000123")
        );
    }

    @Test
    void invalidCodesAreRejected() {

        assertFalse(
                PickupCodeGenerator.isValidFormat(null)
        );

        assertFalse(
                PickupCodeGenerator.isValidFormat("12345")
        );

        assertFalse(
                PickupCodeGenerator.isValidFormat("1234567")
        );

        assertFalse(
                PickupCodeGenerator.isValidFormat("ABC123")
        );

        assertFalse(
                PickupCodeGenerator.isValidFormat("")
        );
    }
}