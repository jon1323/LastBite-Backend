package com.lastbite.backend.dto.product;

import jakarta.validation.constraints.*;

import java.time.OffsetDateTime;

public record ProductCreateRequest(

        @NotNull(message = "매장 ID는 필수입니다.")
        @Positive
        Long storeId,

        @NotNull(message = "카테고리는 필수입니다.")
        @Positive
        Long categoryId,

        @NotBlank(message = "상품명은 필수입니다.")
        @Size(max = 100)
        String name,

        @Size(max = 2000)
        String description,

        @NotNull(message = "정상 가격은 필수입니다.")
        @Positive(message = "정상 가격은 0원보다 커야 합니다.")
        Integer originalPrice,

        @NotNull(message = "할인 가격은 필수입니다.")
        @Positive(message = "할인 가격은 0원보다 커야 합니다.")
        Integer discountPrice,

        @NotNull(message = "재고 수량은 필수입니다.")
        @Positive(message = "등록 수량은 1개 이상이어야 합니다.")
        Integer stock,

        @NotNull(message = "예약 마감 시간은 필수입니다.")
        @Future(message = "예약 마감 시간은 현재보다 이후여야 합니다.")
        OffsetDateTime deadline,

        @NotNull(message = "픽업 시작 시간은 필수입니다.")
        OffsetDateTime pickupStartAt,

        @NotNull(message = "픽업 종료 시간은 필수입니다.")
        @Future(message = "픽업 종료 시간은 현재보다 이후여야 합니다.")
        OffsetDateTime pickupEndAt

) {
}