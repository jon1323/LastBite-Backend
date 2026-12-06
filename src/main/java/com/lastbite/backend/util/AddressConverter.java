package com.lastbite.backend.util;

import com.lastbite.backend.dto.address.KakaoAddressRequest;
import com.lastbite.backend.dto.address.CoordinateRequest;
import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class AddressConverter {

    public CoordinateRequest convert(
            KakaoAddressRequest request
    ) {

        validateRequest(request);

        String roadAddress = request.roadAddress()
                .trim()
                .replaceAll("\\s+", " ");

        String roadname = request.roadname().trim();

        // 행정구역코드
        String admCd = request.bcode();

        // 도로명코드: 시군구코드 + 도로명코드
        String rnMgtSn =
                request.sigunguCode()
                        + request.roadnameCode();

        // 도로명 뒤의 지하여부 및 건물번호 추출
        Pattern pattern = Pattern.compile(
                "(?:^|\\s)"
                        + Pattern.quote(roadname)
                        + "\\s+(?:(지하)\\s*)?"
                        + "([0-9]{1,5})"
                        + "(?:-([0-9]{1,5}))?$"
        );

        Matcher matcher = pattern.matcher(roadAddress);

        if (!matcher.find()) {
            throw new BusinessException(
                    ErrorCode.ADDRESS_INVALID_KEYWORD
            );
        }

        // 지하여부: 지상 0, 지하 1
        String udrtYn =
                matcher.group(1) != null ? "1" : "0";

        // 건물본번
        String buldMnnm = String.valueOf(
                Integer.parseInt(matcher.group(2))
        );

        // 건물부번: 없으면 0
        String buldSlno =
                matcher.group(3) != null
                        ? String.valueOf(
                        Integer.parseInt(matcher.group(3))
                )
                        : "0";

        if ("0".equals(buldMnnm)) {
            throw new BusinessException(
                    ErrorCode.ADDRESS_INVALID_KEYWORD
            );
        }

        // 건물관리번호
        String bdMgtSn = request.buildingCode();

        return new CoordinateRequest(
                admCd,
                rnMgtSn,
                udrtYn,
                buldMnnm,
                buldSlno,
                bdMgtSn
        );
    }

    // 필수 데이터 및 코드 형식 검증
    private void validateRequest(
            KakaoAddressRequest request
    ) {

        if (request == null
                || isBlank(request.roadAddress())
                || isBlank(request.roadname())
                || !matches(request.zonecode(), "[0-9]{5}")
                || !matches(request.bcode(), "[0-9]{10}")
                || !matches(request.sigunguCode(), "[0-9]{5}")
                || !matches(request.roadnameCode(), "[0-9]{7}")
                || !matches(request.buildingCode(), "[0-9]{25}")) {

            throw new BusinessException(
                    ErrorCode.ADDRESS_INVALID_KEYWORD
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean matches(
            String value,
            String regex
    ) {
        return value != null && value.matches(regex);
    }
}