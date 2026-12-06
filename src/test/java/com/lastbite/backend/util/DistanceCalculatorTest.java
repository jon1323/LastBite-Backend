package com.lastbite.backend.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DistanceCalculatorTest {

    @Test
    void sameLocationReturnsZero() {

        double distance =
                DistanceCalculator.calculateDistanceKm(
                        36.0, 127.0,
                        36.0, 127.0
                );

        assertEquals(0.0, distance, 0.000001);
    }

    @Test
    void oneDegreeLatitudeDistance() {

        double distance =
                DistanceCalculator.calculateDistanceKm(
                        0.0, 0.0,
                        1.0, 0.0
                );

        assertEquals(111.195, distance, 0.01);
    }

    @Test
    void boundingBoxContainsCenter() {

        DistanceCalculator.BoundingBox bounds =
                DistanceCalculator.calculateBoundingBox(
                        36.0,
                        127.0,
                        3.0
                );

        assertTrue(
                bounds.minLatitude().doubleValue() < 36.0
        );

        assertTrue(
                bounds.maxLatitude().doubleValue() > 36.0
        );

        assertTrue(
                bounds.minLongitude().doubleValue() < 127.0
        );

        assertTrue(
                bounds.maxLongitude().doubleValue() > 127.0
        );

        assertFalse(bounds.crossesDateLine());
    }

    @Test
    void boundingBoxCrossesDateLine() {

        DistanceCalculator.BoundingBox bounds =
                DistanceCalculator.calculateBoundingBox(
                        0.0,
                        179.99,
                        3.0
                );

        assertTrue(bounds.crossesDateLine());
    }

    @Test
    void invalidCoordinatesAreRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DistanceCalculator.calculateDistanceKm(
                        91.0, 127.0,
                        36.0, 127.0
                )
        );
    }

    @Test
    void invalidRadiusIsRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DistanceCalculator.calculateBoundingBox(
                        36.0,
                        127.0,
                        11.0
                )
        );
    }
}