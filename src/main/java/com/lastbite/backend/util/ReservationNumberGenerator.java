package com.lastbite.backend.util;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.security.SecureRandom;
import java.util.HexFormat;

public final class ReservationNumberGenerator {

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private static final ZoneId KOREA_ZONE =
            ZoneId.of("Asia/Seoul");

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.BASIC_ISO_DATE;

    private ReservationNumberGenerator() {
    }


    // ==============================
    // 예약 번호 생성
    // ==============================

    public static String generate() {

        String date = LocalDate
                .now(KOREA_ZONE)
                .format(DATE_FORMATTER);

        byte[] randomBytes = new byte[6];

        RANDOM.nextBytes(randomBytes);

        String randomCode = HexFormat.of()
                .withUpperCase()
                .formatHex(randomBytes);

        return "LB-" + date + "-" + randomCode;
    }
}