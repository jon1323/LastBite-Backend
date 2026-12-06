package com.lastbite.backend.util;

import com.lastbite.backend.dto.address.KakaoAddressRequest;
import com.lastbite.backend.dto.address.CoordinateRequest;
import com.lastbite.backend.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AddressConverterTest {

    private final AddressConverter converter =
            new AddressConverter();

    @Test
    void convertBaekseokUniversityAddress() {

        // 실제 카카오 우편번호 API 반환 데이터
        KakaoAddressRequest request =
                new KakaoAddressRequest(
                        "충남 천안시 동남구 백석대학로 1",
                        "31065",
                        "4413111900103930000003731",
                        "4413111900",
                        "44131",
                        "3352731",
                        "백석대학로"
                );

        CoordinateRequest result =
                converter.convert(request);

        assertEquals("4413111900", result.admCd());
        assertEquals("441313352731", result.rnMgtSn());
        assertEquals("0", result.udrtYn());
        assertEquals("1", result.buldMnnm());
        assertEquals("0", result.buldSlno());

        assertEquals(
                "4413111900103930000003731",
                result.bdMgtSn()
        );
    }

    @Test
    void rejectNullRequest() {

        assertThrows(
                BusinessException.class,
                () -> converter.convert(null)
        );
    }
}