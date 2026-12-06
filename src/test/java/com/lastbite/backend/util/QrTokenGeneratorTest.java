package com.lastbite.backend.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QrTokenGeneratorTest {

    @Test
    void generatedTokenHasCorrectLength() {

        String token = QrTokenGenerator.generate();

        assertEquals(43, token.length());
    }

    @Test
    void generatedTokenHasValidFormat() {

        String token = QrTokenGenerator.generate();

        assertTrue(
                QrTokenGenerator.isValidFormat(token)
        );
    }

    @Test
    void generatedHashHasCorrectLength() {

        String token = QrTokenGenerator.generate();

        String hash = QrTokenGenerator.hash(token);

        assertEquals(64, hash.length());

        assertTrue(hash.matches("[a-f0-9]{64}"));
    }

    @Test
    void sameTokenProducesSameHash() {

        String token = QrTokenGenerator.generate();

        assertEquals(
                QrTokenGenerator.hash(token),
                QrTokenGenerator.hash(token)
        );
    }

    @Test
    void originalTokenMatchesStoredHash() {

        String token = QrTokenGenerator.generate();

        String hash = QrTokenGenerator.hash(token);

        assertTrue(
                QrTokenGenerator.matches(token, hash)
        );
    }

    @Test
    void differentTokenDoesNotMatch() {

        String firstToken =
                QrTokenGenerator.generate();

        String secondToken =
                QrTokenGenerator.generate();

        String hash =
                QrTokenGenerator.hash(firstToken);

        assertFalse(
                QrTokenGenerator.matches(
                        secondToken,
                        hash
                )
        );
    }

    @Test
    void invalidTokenIsRejected() {

        assertFalse(
                QrTokenGenerator.isValidFormat(null)
        );

        assertFalse(
                QrTokenGenerator.isValidFormat("")
        );

        assertFalse(
                QrTokenGenerator.isValidFormat("123456")
        );

        assertFalse(
                QrTokenGenerator.isValidFormat("invalid token")
        );
    }

    @Test
    void invalidHashIsRejected() {

        String token =
                QrTokenGenerator.generate();

        assertFalse(
                QrTokenGenerator.matches(token, null)
        );

        assertFalse(
                QrTokenGenerator.matches(token, "invalid")
        );
    }

    @Test
    void hashingInvalidTokenThrowsException() {

        assertThrows(
                IllegalArgumentException.class,
                () -> QrTokenGenerator.hash("123456")
        );
    }
}