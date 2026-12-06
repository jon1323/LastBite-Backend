package com.lastbite.backend.dto.address;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record KakaoAddressRequest(

        @NotBlank(message = "도로명주소는 필수입니다.")
        @Size(max = 255)
        String roadAddress,

        @NotBlank(message = "우편번호는 필수입니다.")
        @Pattern(regexp = "^[0-9]{5}$")
        String zonecode,

        @NotBlank(message = "건물관리번호는 필수입니다.")
        @Pattern(regexp = "^[0-9]{25}$")
        String buildingCode,

        @NotBlank(message = "법정동코드는 필수입니다.")
        @Pattern(regexp = "^[0-9]{10}$")
        String bcode,

        @NotBlank(message = "시군구코드는 필수입니다.")
        @Pattern(regexp = "^[0-9]{5}$")
        String sigunguCode,

        @NotBlank(message = "도로명코드는 필수입니다.")
        @Pattern(regexp = "^[0-9]{7}$")
        String roadnameCode,

        @NotBlank(message = "도로명은 필수입니다.")
        @Size(max = 100)
        String roadname

) {
}