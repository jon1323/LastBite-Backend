package com.lastbite.backend.util;

import java.security.SecureRandom;
import java.util.Locale;

public final class PickupCodeGenerator {

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private static final int CODE_BOUND =
            1_000_000;

    private PickupCodeGenerator() {
    }


    // ==============================
    // 6자리 픽업 인증 코드 생성
    // ==============================

    public static String generate() {

        int code = RANDOM.nextInt(CODE_BOUND);

        return String.format(
                Locale.ROOT,
                "%06d",
                code
        );
    }


    // ==============================
    // 인증 코드 형식 검증
    // ==============================

    public static boolean isValidFormat(
            String code
    ) {

        return code != null
                && code.matches("[0-9]{6}");
    }
}