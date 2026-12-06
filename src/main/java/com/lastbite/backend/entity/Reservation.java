package com.lastbite.backend.entity;

import com.lastbite.backend.entity.enums.ReservationStatus;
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
@Table(name = "reservation")
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;


    @Column(
            name = "reservation_number",
            nullable = false,
            unique = true,
            length = 50
    )
    private String reservationNumber;


    @Column(nullable = false)
    private int quantity;


    @Column(name = "unit_price", nullable = false)
    private int unitPrice;


    @Column(name = "total_price", nullable = false)
    private int totalPrice;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ReservationStatus status =
            ReservationStatus.CONFIRMED;


    @Column(
            name = "reserved_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime reservedAt;


    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;


    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;


    // ==============================
    // 예약 최초 저장
    // ==============================

    @PrePersist
    protected void onCreate() {

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        validateReservationValues(
                quantity,
                unitPrice
        );

        this.totalPrice =
                calculateTotalPrice(
                        quantity,
                        unitPrice
                );

        this.reservedAt = now;
        this.updatedAt = now;
    }


    // ==============================
    // 예약 수정 시간 갱신
    // ==============================

    @PreUpdate
    protected void onUpdate() {

        this.updatedAt =
                LocalDateTime.now(ZoneOffset.UTC);
    }


    // ==============================
    // 예약 소유권 확인
    // ==============================

    public boolean isOwnedBy(Long memberId) {

        return memberId != null
                && member.getId().equals(memberId);
    }


    // ==============================
    // 판매자 소유권 확인
    // ==============================

    public boolean isOwnedBySeller(Long memberId) {

        return product.isOwnedBy(memberId);
    }


    // ==============================
    // 예약 상태 확인
    // ==============================

    public boolean isConfirmed() {

        return status == ReservationStatus.CONFIRMED;
    }

    public boolean isCancelled() {

        return status == ReservationStatus.CANCELLED;
    }

    public boolean isCompleted() {

        return status == ReservationStatus.COMPLETED;
    }

    public boolean isNoShow() {

        return status == ReservationStatus.NO_SHOW;
    }


    // ==============================
    // 예약 취소 가능 여부
    // ==============================

    public boolean canCancel() {

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        return isConfirmed()
                && now.isBefore(product.getDeadline());
    }


    // ==============================
    // 예약 취소
    // ==============================

    public void cancel() {

        validateConfirmedStatus();

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        if (!now.isBefore(product.getDeadline())) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_CANCEL_DEADLINE_EXCEEDED
            );
        }

        this.status = ReservationStatus.CANCELLED;
        this.cancelledAt = now;
    }


    // ==============================
    // 예약 완료
    // ==============================

    public void complete() {

        validateConfirmedStatus();

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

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

        this.status = ReservationStatus.COMPLETED;
    }


    // ==============================
    // 미수령 처리
    // ==============================

    public void markNoShow() {

        validateConfirmedStatus();

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        if (now.isBefore(product.getPickupEndAt())) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_INVALID_STATUS
            );
        }

        this.status = ReservationStatus.NO_SHOW;
    }


    // ==============================
    // 예약 상태 검증
    // ==============================

    private void validateConfirmedStatus() {

        if (isCancelled()) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_ALREADY_CANCELLED
            );
        }

        if (isCompleted()) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_ALREADY_COMPLETED
            );
        }

        if (!isConfirmed()) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_INVALID_STATUS
            );
        }
    }


    // ==============================
    // 예약 수량 및 금액 검증
    // ==============================

    public static void validateReservationValues(
            int quantity,
            int unitPrice
    ) {

        if (quantity <= 0) {

            throw new BusinessException(
                    ErrorCode.INVALID_RESERVATION_QUANTITY
            );
        }

        if (unitPrice <= 0) {

            throw new BusinessException(
                    ErrorCode.INVALID_RESERVATION_AMOUNT
            );
        }

        calculateTotalPrice(quantity, unitPrice);
    }


    // ==============================
    // 총 예약 금액 계산
    // ==============================

    public static int calculateTotalPrice(
            int quantity,
            int unitPrice
    ) {

        if (quantity <= 0 || unitPrice <= 0) {

            throw new BusinessException(
                    ErrorCode.INVALID_RESERVATION_AMOUNT
            );
        }

        try {

            return Math.multiplyExact(
                    quantity,
                    unitPrice
            );

        } catch (ArithmeticException e) {

            throw new BusinessException(
                    ErrorCode.INVALID_RESERVATION_AMOUNT
            );
        }
    }
}