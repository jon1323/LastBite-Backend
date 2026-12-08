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

    @Column(name = "verification_code", length = 255)
    private String verificationCode;

    @Column(name = "qr_issued_at")
    private LocalDateTime qrIssuedAt;

    @Column(name = "qr_expires_at")
    private LocalDateTime qrExpiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PickupStatus status = PickupStatus.PENDING;

    @Column(name = "picked_up_at")
    private LocalDateTime pickedUpAt;


    // ==============================
    // 소유권 검증
    // ==============================

    public boolean isOwnedBy(Long memberId) {

        return reservation.isOwnedBy(memberId);
    }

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
    // 픽업 가능 여부
    // ==============================

    public boolean canPickup() {

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        return isPending()
                && reservation.isConfirmed()
                && !now.isBefore(
                reservation.getProduct()
                        .getPickupStartAt()
        )
                && now.isBefore(
                reservation.getProduct()
                        .getPickupEndAt()
        );
    }


    // ==============================
    // QR 인증 토큰 발급
    // ==============================

    public void issueQrToken(String tokenHash) {

        validatePendingStatus();

        if (!reservation.isConfirmed()) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_INVALID_STATUS
            );
        }

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        LocalDateTime pickupEndAt =
                reservation.getProduct()
                        .getPickupEndAt();

        if (!now.isBefore(pickupEndAt)) {

            throw new BusinessException(
                    ErrorCode.PICKUP_EXPIRED
            );
        }

        if (tokenHash == null
                || !tokenHash.matches("[a-f0-9]{64}")) {

            throw new BusinessException(
                    ErrorCode.PICKUP_INVALID_CODE
            );
        }

        LocalDateTime expiresAt =
                now.plusMinutes(5);

        if (expiresAt.isAfter(pickupEndAt)) {

            expiresAt = pickupEndAt;
        }

        this.verificationCode = tokenHash;
        this.qrIssuedAt = now;
        this.qrExpiresAt = expiresAt;
    }


    // ==============================
    // QR 토큰 유효 여부
    // ==============================

    public boolean hasValidQrToken() {

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        return isPending()
                && reservation.isConfirmed()
                && verificationCode != null
                && verificationCode.matches("[a-f0-9]{64}")
                && qrIssuedAt != null
                && qrExpiresAt != null
                && !now.isBefore(qrIssuedAt)
                && now.isBefore(qrExpiresAt);
    }


    // ==============================
    // QR 토큰 무효화
    // ==============================

    public void invalidateQrToken() {

        this.verificationCode = null;
        this.qrIssuedAt = null;
        this.qrExpiresAt = null;
    }


    // ==============================
    // 픽업 완료
    // ==============================

    public void complete() {
        completeInternal(true);
    }

    // 판매자 수동 픽업 전용 (서비스에서 권한 및 소유권 검증)
    public void completeManually() {
        completeInternal(false);
    }

    private void completeInternal(boolean requireQr) {

        validatePendingStatus();

        if (!reservation.isConfirmed()) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_INVALID_STATUS
            );
        }

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        if (now.isBefore(
                reservation.getProduct()
                        .getPickupStartAt()
        )) {

            throw new BusinessException(
                    ErrorCode.PICKUP_NOT_STARTED
            );
        }

        if (!now.isBefore(
                reservation.getProduct()
                        .getPickupEndAt()
        )) {

            throw new BusinessException(
                    ErrorCode.PICKUP_EXPIRED
            );
        }

        if (requireQr && !hasValidQrToken()) {

            throw new BusinessException(
                    ErrorCode.PICKUP_INVALID_CODE
            );
        }

        this.status = PickupStatus.COMPLETED;
        this.pickedUpAt = now;

        invalidateQrToken();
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

        invalidateQrToken();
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
                reservation.getProduct()
                        .getPickupEndAt()
        )) {

            throw new BusinessException(
                    ErrorCode.PICKUP_INVALID_STATUS
            );
        }

        this.status = PickupStatus.EXPIRED;

        invalidateQrToken();
    }


    // ==============================
    // 대기 상태 검증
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