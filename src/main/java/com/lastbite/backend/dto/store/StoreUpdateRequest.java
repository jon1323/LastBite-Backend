package com.lastbite.backend.dto.store;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record StoreUpdateRequest(

        @NotBlank(message = "매장명을 입력해주세요.")
        @Size(max = 100, message = "매장명은 100자 이하여야 합니다.")
        String name,

        @Size(max = 2000, message = "매장 설명은 2000자 이하여야 합니다.")
        String description,

        @NotBlank(message = "매장 주소를 입력해주세요.")
        @Size(max = 255, message = "주소는 255자 이하여야 합니다.")
        String address,

        @Size(max = 100, message = "상세 주소는 100자 이하여야 합니다.")
        String detailAddress,

        @NotNull(message = "위도를 입력해주세요.")
        @DecimalMin(value = "-90.0", message = "위도 범위가 올바르지 않습니다.")
        @DecimalMax(value = "90.0", message = "위도 범위가 올바르지 않습니다.")
        @Digits(integer = 3, fraction = 7)
        BigDecimal latitude,

        @NotNull(message = "경도를 입력해주세요.")
        @DecimalMin(value = "-180.0", message = "경도 범위가 올바르지 않습니다.")
        @DecimalMax(value = "180.0", message = "경도 범위가 올바르지 않습니다.")
        @Digits(integer = 3, fraction = 7)
        BigDecimal longitude,

        @NotBlank(message = "매장 전화번호를 입력해주세요.")
        @Size(max = 20)
        @Pattern(
                regexp = "^[0-9]{2,4}-?[0-9]{3,4}-?[0-9]{4}$",
                message = "올바른 전화번호를 입력해주세요."
        )
        String phone

) {
}