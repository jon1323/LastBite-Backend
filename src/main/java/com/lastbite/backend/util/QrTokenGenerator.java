package com.lastbite.backend.util;

import java.nio.charset.StandardCharsets;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import java.util.Base64;
import java.util.HexFormat;

public final class QrTokenGenerator {

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private static final int TOKEN_BYTE_LENGTH = 32;

    private QrTokenGenerator() {
    }


    // ==============================
    // 256비트 무작위 토큰 생성
    // ==============================

    public static String generate() {

        byte[] randomBytes =
                new byte[TOKEN_BYTE_LENGTH];

        RANDOM.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }


    // ==============================
    // 토큰 형식 검증
    // ==============================

    public static boolean isValidFormat(String token) {

        if (token == null
                || !token.matches("[A-Za-z0-9_-]{43}")) {

            return false;
        }

        try {

            byte[] decoded =
                    Base64.getUrlDecoder().decode(token);

            return decoded.length == TOKEN_BYTE_LENGTH
                    && Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(decoded)
                    .equals(token);

        } catch (IllegalArgumentException e) {

            return false;
        }
    }


    // ==============================
    // SHA-256 해시 생성
    // ==============================

    public static String hash(String token) {

        if (!isValidFormat(token)) {

            throw new IllegalArgumentException(
                    "Invalid QR token format"
            );
        }

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hashedBytes =
                    digest.digest(
                            token.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

            return HexFormat.of()
                    .formatHex(hashedBytes);

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "SHA-256 algorithm unavailable",
                    e
            );
        }
    }


    // ==============================
    // QR 토큰 일치 여부 확인
    // ==============================

    public static boolean matches(
            String token,
            String storedHash
    ) {

        if (!isValidFormat(token)
                || storedHash == null
                || !storedHash.matches("[a-f0-9]{64}")) {

            return false;
        }

        byte[] inputHashBytes =
                HexFormat.of().parseHex(hash(token));

        byte[] storedHashBytes =
                HexFormat.of().parseHex(storedHash);

        return MessageDigest.isEqual(
                inputHashBytes,
                storedHashBytes
        );
    }
}