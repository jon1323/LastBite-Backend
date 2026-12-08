
package com.lastbite.backend.dto.store;

import jakarta.validation.constraints.*;

public record StoreCreateRequest(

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

        @NotBlank(message = "매장 전화번호를 입력해주세요.")
        @Size(max = 20)
        @Pattern(
                regexp = "^[0-9]{2,4}-?[0-9]{3,4}-?[0-9]{4}$",
                message = "올바른 전화번호를 입력해주세요."
        )
        String phone

) {
}
