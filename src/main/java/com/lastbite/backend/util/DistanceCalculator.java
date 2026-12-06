package com.lastbite.backend.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class DistanceCalculator {

    private static final double EARTH_RADIUS_KM = 6371.0088;

    private DistanceCalculator() {
    }


    // ==============================
    // 두 좌표 사이의 거리 계산
    // ==============================

    public static double calculateDistanceKm(
            double latitude1,
            double longitude1,
            double latitude2,
            double longitude2
    ) {

        validateCoordinates(latitude1, longitude1);
        validateCoordinates(latitude2, longitude2);

        double lat1 = Math.toRadians(latitude1);
        double lat2 = Math.toRadians(latitude2);

        double deltaLat =
                Math.toRadians(latitude2 - latitude1);

        double deltaLon =
                Math.toRadians(longitude2 - longitude1);

        double a =
                Math.pow(Math.sin(deltaLat / 2), 2)
                        + Math.cos(lat1)
                        * Math.cos(lat2)
                        * Math.pow(
                        Math.sin(deltaLon / 2),
                        2
                );

        // 부동소수점 계산 오차 방지
        a = Math.max(0.0, Math.min(1.0, a));

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return EARTH_RADIUS_KM * c;
    }


    // ==============================
    // 검색 범위 Bounding Box 계산
    // ==============================

    public static BoundingBox calculateBoundingBox(
            double latitude,
            double longitude,
            double radiusKm
    ) {

        validateCoordinates(latitude, longitude);

        if (!Double.isFinite(radiusKm)
                || radiusKm <= 0
                || radiusKm > 10) {

            throw new IllegalArgumentException(
                    "검색 반경은 0km 초과 10km 이하여야 합니다."
            );
        }

        double angularDistance =
                radiusKm / EARTH_RADIUS_KM;

        double latitudeRad =
                Math.toRadians(latitude);

        double minLatitude =
                latitudeRad - angularDistance;

        double maxLatitude =
                latitudeRad + angularDistance;

        double minLongitude;
        double maxLongitude;

        boolean crossesDateLine = false;

        // 극점에 도달하지 않는 경우
        if (minLatitude > -Math.PI / 2
                && maxLatitude < Math.PI / 2) {

            double ratio =
                    Math.sin(angularDistance)
                            / Math.cos(latitudeRad);

            double deltaLongitude =
                    Math.asin(
                            Math.max(
                                    -1.0,
                                    Math.min(1.0, ratio)
                            )
                    );

            minLongitude = normalizeLongitude(
                    longitude
                            - Math.toDegrees(deltaLongitude)
            );

            maxLongitude = normalizeLongitude(
                    longitude
                            + Math.toDegrees(deltaLongitude)
            );

            crossesDateLine =
                    minLongitude > maxLongitude;

        } else {

            // 극점을 포함하는 경우
            minLatitude = Math.max(
                    minLatitude,
                    -Math.PI / 2
            );

            maxLatitude = Math.min(
                    maxLatitude,
                    Math.PI / 2
            );

            minLongitude = -180.0;
            maxLongitude = 180.0;
        }

        return new BoundingBox(

                toLowerBound(
                        Math.toDegrees(minLatitude)
                ),

                toUpperBound(
                        Math.toDegrees(maxLatitude)
                ),

                toLowerBound(minLongitude),

                toUpperBound(maxLongitude),

                crossesDateLine
        );
    }


    // ==============================
    // 좌표 유효성 검증
    // ==============================

    private static void validateCoordinates(
            double latitude,
            double longitude
    ) {

        if (!Double.isFinite(latitude)
                || !Double.isFinite(longitude)
                || latitude < -90
                || latitude > 90
                || longitude < -180
                || longitude > 180) {

            throw new IllegalArgumentException(
                    "유효하지 않은 좌표입니다."
            );
        }
    }


    // ==============================
    // 경도 범위 정규화
    // ==============================

    private static double normalizeLongitude(
            double longitude
    ) {

        while (longitude > 180) {
            longitude -= 360;
        }

        while (longitude < -180) {
            longitude += 360;
        }

        return longitude;
    }


    // ==============================
    // 검색 범위 정밀도 처리
    // ==============================

    private static BigDecimal toLowerBound(
            double value
    ) {

        return BigDecimal.valueOf(value)
                .setScale(7, RoundingMode.FLOOR);
    }

    private static BigDecimal toUpperBound(
            double value
    ) {

        return BigDecimal.valueOf(value)
                .setScale(7, RoundingMode.CEILING);
    }


    // ==============================
    // 검색 좌표 범위
    // ==============================

    public record BoundingBox(

            BigDecimal minLatitude,

            BigDecimal maxLatitude,

            BigDecimal minLongitude,

            BigDecimal maxLongitude,

            boolean crossesDateLine

    ) {
    }
}