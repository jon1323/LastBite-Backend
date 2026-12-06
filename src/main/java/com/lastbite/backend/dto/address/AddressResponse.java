package com.lastbite.backend.dto.address;

public record AddressResponse(

        // 기본 주소 정보
        String roadAddress,
        String jibunAddress,
        String zipCode,
        String buildingName,

        // 건물 식별 정보
        String admCd,
        String rnMgtSn,
        String bdMgtSn,
        String udrtYn,
        String buldMnnm,
        String buldSlno

) {
}