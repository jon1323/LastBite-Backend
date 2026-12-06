package com.lastbite.backend.entity;

import com.lastbite.backend.entity.enums.PickupStatus;
import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;

import jakarta.persistence.*;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "pickup")
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pickup extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "reservation_id",
            nullable = false,
            unique = true
    )
    private Reservation reservation;


    @Column(
            name = "verification_code",
            nullable = false,
            length = 255
    )
    private String verificationCode;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PickupStatus status =
            PickupStatus.PENDING;


    @Column(name = "picked_up_at")
    private LocalDateTime pickedUpAt;


    // ==============================
    // 소비자 소유권 확인
    // ==============================

    public boolean isOwnedBy(Long memberId) {

        return reservation.isOwnedBy(memberId);
    }


    // ==============================
    // 판매자 소유권 확인
    // ==============================

    public boolean isOwnedBySeller(Long memberId) {

        return reservation.isOwnedBySeller(memberId);
    }


    // ==============================
    // 픽업 상태 확인
    // ==============================

    public boolean isPending() {

        return status == PickupStatus.PENDING;
    }

    public boolean isCompleted() {

        return status == PickupStatus.COMPLETED;
    }

    public boolean isCancelled() {

        return status == PickupStatus.CANCELLED;
    }

    public boolean isExpired() {

        return status == PickupStatus.EXPIRED;
    }


    // ==============================
    // 픽업 가능 여부 확인
    // ==============================

    public boolean canPickup() {

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        Product product =
                reservation.getProduct();

        return isPending()
                && reservation.isConfirmed()
                && !now.isBefore(
                product.getPickupStartAt()
        )
                && now.isBefore(
                product.getPickupEndAt()
        );
    }


    // ==============================
    // 픽업 완료
    // ==============================

    public void complete() {

        validatePendingStatus();

        if (!reservation.isConfirmed()) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_INVALID_STATUS
            );
        }

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        Product product =
                reservation.getProduct();

        if (now.isBefore(product.getPickupStartAt())) {

            throw new BusinessException(
                    ErrorCode.PICKUP_NOT_STARTED
            );
        }

        if (!now.isBefore(product.getPickupEndAt())) {

            throw new BusinessException(
                    ErrorCode.PICKUP_EXPIRED
            );
        }

        this.status = PickupStatus.COMPLETED;
        this.pickedUpAt = now;
    }


    // ==============================
    // 픽업 취소
    // ==============================

    public void cancel() {

        validatePendingStatus();

        if (!reservation.isCancelled()) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_INVALID_STATUS
            );
        }

        this.status = PickupStatus.CANCELLED;
    }


    // ==============================
    // 픽업 만료
    // ==============================

    public void expire() {

        validatePendingStatus();

        if (!reservation.isNoShow()) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_INVALID_STATUS
            );
        }

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        if (now.isBefore(
                reservation.getProduct().getPickupEndAt()
        )) {

            throw new BusinessException(
                    ErrorCode.PICKUP_INVALID_STATUS
            );
        }

        this.status = PickupStatus.EXPIRED;
    }


    // ==============================
    // 픽업 인증 코드 재발급
    // ==============================

    public void updateVerificationCode(
            String encodedVerificationCode
    ) {

        validatePendingStatus();

        if (!reservation.isConfirmed()) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_INVALID_STATUS
            );
        }

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        if (!now.isBefore(
                reservation.getProduct().getPickupEndAt()
        )) {

            throw new BusinessException(
                    ErrorCode.PICKUP_EXPIRED
            );
        }

        if (encodedVerificationCode == null
                || encodedVerificationCode.isBlank()
                || encodedVerificationCode.length() > 255) {

            throw new BusinessException(
                    ErrorCode.PICKUP_INVALID_CODE
            );
        }

        this.verificationCode =
                encodedVerificationCode;
    }


    // ==============================
    // 픽업 상태 검증
    // ==============================

    private void validatePendingStatus() {

        if (isCompleted()) {

            throw new BusinessException(
                    ErrorCode.PICKUP_ALREADY_COMPLETED
            );
        }

        if (isExpired()) {

            throw new BusinessException(
                    ErrorCode.PICKUP_EXPIRED
            );
        }

        if (!isPending()) {

            throw new BusinessException(
                    ErrorCode.PICKUP_INVALID_STATUS
            );
        }
    }
}