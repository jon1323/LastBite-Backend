package com.lastbite.backend.dto.product;

import com.lastbite.backend.entity.enums.ProductSortType;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public record ProductSearchRequest(

        @DecimalMin(
                value = "-90.0",
                message = "위도는 -90 이상이어야 합니다."
        )
        @DecimalMax(
                value = "90.0",
                message = "위도는 90 이하여야 합니다."
        )
        Double latitude,

        @DecimalMin(
                value = "-180.0",
                message = "경도는 -180 이상이어야 합니다."
        )
        @DecimalMax(
                value = "180.0",
                message = "경도는 180 이하여야 합니다."
        )
        Double longitude,

        @DecimalMin(
                value = "1.0",
                message = "검색 반경은 최소 1km입니다."
        )
        @DecimalMax(
                value = "10.0",
                message = "검색 반경은 최대 10km입니다."
        )
        Double radiusKm,

        @Size(
                max = 50,
                message = "카테고리 이름은 50자 이하여야 합니다."
        )
        String category,

        @Size(
                max = 100,
                message = "검색어는 100자 이하여야 합니다."
        )
        String keyword,

        ProductSortType sort

) {

    // 기본값 및 입력값 정규화
    public ProductSearchRequest {

        if (radiusKm == null) {
            radiusKm = 3.0;
        }

        if (sort == null) {
            sort = latitude != null && longitude != null
                    ? ProductSortType.DISTANCE
                    : ProductSortType.LATEST;
        }

        category = normalize(category);
        keyword = normalize(keyword);

        if ("전체".equals(category)
                || "ALL".equalsIgnoreCase(category)) {

            category = null;
        }
    }


    // 위치 정보 존재 여부
    public boolean hasLocation() {

        return latitude != null
                && longitude != null;
    }


    // 위도와 경도는 함께 입력
    @AssertTrue(
            message = "위도와 경도는 함께 입력해야 합니다."
    )
    public boolean isLocationValid() {

        return (latitude == null && longitude == null)
                || (latitude != null && longitude != null);
    }


    // 유효한 숫자 검증
    @AssertTrue(
            message = "위치와 검색 반경은 유효한 숫자여야 합니다."
    )
    public boolean isFiniteValuesValid() {

        return (latitude == null || Double.isFinite(latitude))
                && (longitude == null || Double.isFinite(longitude))
                && Double.isFinite(radiusKm);
    }


    // 거리순 정렬 시 위치 정보 필수
    @AssertTrue(
            message = "거리순 정렬에는 위치 정보가 필요합니다."
    )
    public boolean isSortValid() {

        return sort != ProductSortType.DISTANCE
                || hasLocation();
    }


    // 공백 및 빈 문자열 처리
    private static String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}