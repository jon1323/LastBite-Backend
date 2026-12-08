package com.lastbite.backend.service;

import com.lastbite.backend.dto.pickup.PickupResponse;
import com.lastbite.backend.dto.pickup.PickupQrResponse;
import com.lastbite.backend.dto.pickup.PickupQrVerifyRequest;
import com.lastbite.backend.dto.pickup.PickupQrVerifyResponse;
import com.lastbite.backend.dto.pickup.PickupCompleteRequest;

import com.lastbite.backend.entity.Member;
import com.lastbite.backend.entity.Pickup;
import com.lastbite.backend.entity.Product;
import com.lastbite.backend.entity.Reservation;

import com.lastbite.backend.entity.enums.MemberRole;
import com.lastbite.backend.entity.enums.MemberStatus;
import com.lastbite.backend.entity.enums.PickupStatus;

import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;

import com.lastbite.backend.repository.MemberRepository;
import com.lastbite.backend.repository.ProductRepository;
import com.lastbite.backend.repository.ReservationRepository;
import com.lastbite.backend.repository.PickupRepository;

import com.lastbite.backend.util.QrTokenGenerator;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PickupService {

    private final MemberRepository memberRepository;
    private final ProductRepository productRepository;
    private final ReservationRepository reservationRepository;
    private final PickupRepository pickupRepository;

    private static final long QR_REISSUE_INTERVAL_SECONDS = 10;


    // ==============================
    // 소비자 픽업 정보 조회
    // ==============================

    public PickupResponse getMyPickup(
            Long memberId,
            Long reservationId
    ) {

        validateConsumer(memberId);

        Pickup pickup =
                pickupRepository
                        .findByReservation_IdAndReservation_Member_Id(
                                reservationId,
                                memberId
                        )
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.PICKUP_NOT_FOUND
                                )
                        );

        return PickupResponse.from(pickup);
    }


    // ==============================
    // QR 토큰 발급 및 재발급
    // ==============================

    @Transactional(
            isolation = Isolation.READ_COMMITTED
    )
    public PickupQrResponse issueQrToken(
            Long memberId,
            Long reservationId
    ) {

        // 1. 소비자 권한 검증

        validateConsumer(memberId);

        // 2. 예약 소유권 사전 확인

        if (!reservationRepository.existsByIdAndMember_Id(
                reservationId,
                memberId
        )) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_NOT_FOUND
            );
        }

        // 3. 상품 → 예약 → 픽업 순서로 잠금

        Reservation reservation =
                lockReservationWithProduct(
                        reservationId
                );

        validateConsumerOwnership(
                reservation,
                memberId
        );

        Pickup pickup =
                findPickupForUpdate(
                        reservationId
                );

        // 4. 픽업 상태 검증

        validatePendingPickup(pickup);

        // 5. 픽업 종료 시간 검증

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        if (!now.isBefore(
                reservation.getProduct()
                        .getPickupEndAt()
        )) {

            throw new BusinessException(
                    ErrorCode.PICKUP_EXPIRED
            );
        }

        // 6. QR 재발급 간격 검증

        validateQrIssueInterval(
                pickup,
                now
        );

        // 7. QR 토큰 생성

        String qrToken =
                QrTokenGenerator.generate();

        String tokenHash =
                QrTokenGenerator.hash(qrToken);

        // 8. QR 토큰 해시 및 유효기간 저장
        // 기존 QR 토큰은 즉시 무효화

        pickup.issueQrToken(tokenHash);

        pickupRepository.flush();

        // 9. 소비자에게만 원본 토큰 반환

        return PickupQrResponse.from(
                pickup,
                qrToken
        );
    }


    // ==============================
    // 판매자 픽업 목록 조회
    // ==============================

    public List<PickupResponse> getSellerPickups(
            Long memberId,
            PickupStatus status
    ) {

        validateSeller(memberId);

        List<Pickup> pickups;

        if (status == null) {

            pickups =
                    pickupRepository
                            .findByReservation_Product_Store_Member_IdOrderByCreatedAtDesc(
                                    memberId
                            );

        } else {

            pickups =
                    pickupRepository
                            .findByReservation_Product_Store_Member_IdAndStatusOrderByCreatedAtDesc(
                                    memberId,
                                    status
                            );
        }

        return pickups.stream()
                .map(PickupResponse::from)
                .toList();
    }


    // ==============================
    // 판매자 픽업 상세 조회
    // ==============================

    public PickupResponse getSellerPickup(
            Long memberId,
            Long reservationId
    ) {

        validateSeller(memberId);

        Pickup pickup =
                pickupRepository
                        .findByReservation_IdAndReservation_Product_Store_Member_Id(
                                reservationId,
                                memberId
                        )
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.PICKUP_NOT_FOUND
                                )
                        );

        return PickupResponse.from(pickup);
    }


    // ==============================
    // 판매자 QR 토큰 인증
    // ==============================

    public PickupQrVerifyResponse verifyQrToken(
            Long memberId,
            PickupQrVerifyRequest request
    ) {

        // 1. 판매자 권한 검증

        validateSeller(memberId);

        // 2. QR 토큰 형식 검증

        String qrToken = request.qrToken();

        validateQrTokenFormat(qrToken);

        // 3. QR 토큰 해시 생성

        String tokenHash =
                QrTokenGenerator.hash(qrToken);

        // 4. 판매자 소유 매장의 픽업 정보 조회

        Pickup pickup =
                pickupRepository
                        .findByVerificationCodeAndStatusAndReservation_Product_Store_Member_Id(
                                tokenHash,
                                PickupStatus.PENDING,
                                memberId
                        )
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.QR_TOKEN_INVALID
                                )
                        );

        // 5. 판매자 소유권 검증

        validateSellerOwnership(
                pickup.getReservation(),
                memberId
        );

        // 6. 픽업 상태 검증

        validatePendingPickup(pickup);

        // 7. 픽업 가능 시간 검증

        validatePickupTime(
                pickup.getReservation().getProduct()
        );

        // 8. QR 토큰 유효성 검증

        validateQrToken(
                pickup,
                qrToken
        );

        // 9. 인증 성공 및 예약 정보 반환
        // 아직 픽업 완료 상태로 변경하지 않음

        return PickupQrVerifyResponse.from(
                pickup
        );
    }


    // ==============================
    // 판매자 픽업 완료
    // ==============================

    @Transactional(
            isolation = Isolation.READ_COMMITTED
    )
    public PickupResponse completePickup(
            Long memberId,
            Long reservationId,
            PickupCompleteRequest request
    ) {

        // 1. 판매자 권한 검증

        validateSeller(memberId);

        // 2. QR 토큰 형식 검증

        String qrToken = request.qrToken();

        validateQrTokenFormat(qrToken);

        // 3. QR 토큰 해시 생성

        String tokenHash =
                QrTokenGenerator.hash(qrToken);

        // 4. 판매자 소유권 및 예약 ID 사전 확인
        // Entity를 미리 조회하지 않고 ID만 조회

        Long matchedReservationId =
                pickupRepository
                        .findReservationIdByQrTokenHash(
                                tokenHash,
                                PickupStatus.PENDING,
                                memberId
                        )
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.QR_TOKEN_INVALID
                                )
                        );

        if (!matchedReservationId.equals(
                reservationId
        )) {

            throw new BusinessException(
                    ErrorCode.QR_TOKEN_INVALID
            );
        }

        // 5. 상품 → 예약 → 픽업 순서로 잠금

        Reservation reservation =
                lockReservationWithProduct(
                        reservationId
                );

        // 6. 판매자 소유권 재검증

        validateSellerOwnership(
                reservation,
                memberId
        );

        Pickup pickup =
                findPickupForUpdate(
                        reservationId
                );

        // 7. 픽업 상태 재검증

        validatePendingPickup(pickup);

        // 8. 픽업 가능 시간 재검증

        validatePickupTime(
                reservation.getProduct()
        );

        // 9. QR 토큰 재검증

        validateQrToken(
                pickup,
                qrToken
        );

        // 10. 픽업 완료 및 QR 토큰 무효화

        pickup.complete();

        // 11. 예약 완료

        reservation.complete();

        // 12. 변경 사항 반영

        pickupRepository.flush();

        // 13. 픽업 완료 응답 반환

        return PickupResponse.from(
                pickup
        );
    }


    // ==============================
    // 판매자 수동 픽업 완료
    // ==============================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PickupResponse completePickupManually(
            Long memberId,
            Long reservationId
    ) {
        validateSeller(memberId);

        // 기존 QR 완료 및 예약 취소와 동일한 잠금 순서
        Reservation reservation = lockReservationWithProduct(reservationId);
        validateSellerOwnership(reservation, memberId);

        Pickup pickup = findPickupForUpdate(reservationId);
        validatePendingPickup(pickup);
        validatePickupTime(reservation.getProduct());

        pickup.completeManually();
        reservation.complete();
        pickupRepository.flush();

        return PickupResponse.from(pickup);
    }


    // ==============================
    // QR 토큰 형식 검증
    // ==============================

    private void validateQrTokenFormat(
            String qrToken
    ) {

        if (!QrTokenGenerator.isValidFormat(
                qrToken
        )) {

            throw new BusinessException(
                    ErrorCode.QR_TOKEN_INVALID
            );
        }
    }


    // ==============================
    // QR 토큰 유효성 검증
    // ==============================

    private void validateQrToken(
            Pickup pickup,
            String qrToken
    ) {

        validateQrTokenFormat(qrToken);

        if (pickup.getVerificationCode() == null
                || pickup.getQrIssuedAt() == null
                || pickup.getQrExpiresAt() == null) {

            throw new BusinessException(
                    ErrorCode.QR_TOKEN_NOT_ISSUED
            );
        }

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        if (now.isBefore(
                pickup.getQrIssuedAt()
        )) {

            throw new BusinessException(
                    ErrorCode.QR_TOKEN_INVALID
            );
        }

        if (!now.isBefore(
                pickup.getQrExpiresAt()
        )) {

            throw new BusinessException(
                    ErrorCode.QR_TOKEN_EXPIRED
            );
        }

        if (!QrTokenGenerator.matches(
                qrToken,
                pickup.getVerificationCode()
        )) {

            throw new BusinessException(
                    ErrorCode.QR_TOKEN_INVALID
            );
        }
    }


    // ==============================
    // QR 재발급 간격 검증
    // ==============================

    private void validateQrIssueInterval(
            Pickup pickup,
            LocalDateTime now
    ) {

        LocalDateTime lastIssuedAt =
                pickup.getQrIssuedAt();

        if (lastIssuedAt == null) {

            return;
        }

        LocalDateTime nextAvailableAt =
                lastIssuedAt.plusSeconds(
                        QR_REISSUE_INTERVAL_SECONDS
                );

        if (now.isBefore(nextAvailableAt)) {

            throw new BusinessException(
                    ErrorCode.QR_TOKEN_ISSUE_TOO_FREQUENT
            );
        }
    }


    // ==============================
    // 픽업 가능 시간 검증
    // ==============================

    private void validatePickupTime(
            Product product
    ) {

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        if (now.isBefore(
                product.getPickupStartAt()
        )) {

            throw new BusinessException(
                    ErrorCode.PICKUP_NOT_STARTED
            );
        }

        if (!now.isBefore(
                product.getPickupEndAt()
        )) {

            throw new BusinessException(
                    ErrorCode.PICKUP_EXPIRED
            );
        }
    }


    // ==============================
    // 픽업 대기 상태 검증
    // ==============================

    private void validatePendingPickup(
            Pickup pickup
    ) {

        if (pickup.isCompleted()) {

            throw new BusinessException(
                    ErrorCode.PICKUP_ALREADY_COMPLETED
            );
        }

        if (pickup.isExpired()) {

            throw new BusinessException(
                    ErrorCode.PICKUP_EXPIRED
            );
        }

        if (!pickup.isPending()) {

            throw new BusinessException(
                    ErrorCode.PICKUP_INVALID_STATUS
            );
        }

        if (!pickup.getReservation()
                .isConfirmed()) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_INVALID_STATUS
            );
        }
    }


    // ==============================
    // 상품 및 예약 비관적 잠금
    // ==============================

    private Reservation lockReservationWithProduct(
            Long reservationId
    ) {

        Long productId =
                reservationRepository
                        .findProductIdByReservationId(
                                reservationId
                        )
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.RESERVATION_NOT_FOUND
                                )
                        );

        productRepository
                .findByIdForUpdate(productId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.PRODUCT_NOT_FOUND
                        )
                );

        return reservationRepository
                .findByIdForUpdate(
                        reservationId
                )
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.RESERVATION_NOT_FOUND
                        )
                );
    }


    // ==============================
    // 픽업 비관적 잠금
    // ==============================

    private Pickup findPickupForUpdate(
            Long reservationId
    ) {

        return pickupRepository
                .findByReservationIdForUpdate(
                        reservationId
                )
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.PICKUP_NOT_FOUND
                        )
                );
    }


    // ==============================
    // 소비자 회원 검증
    // ==============================

    private Member validateConsumer(
            Long memberId
    ) {

        Member member =
                findActiveMember(memberId);

        if (member.getRole()
                != MemberRole.CONSUMER) {

            throw new BusinessException(
                    ErrorCode.CONSUMER_REQUIRED
            );
        }

        return member;
    }


    // ==============================
    // 판매자 회원 검증
    // ==============================

    private Member validateSeller(
            Long memberId
    ) {

        Member member =
                findActiveMember(memberId);

        if (member.getRole()
                != MemberRole.SELLER) {

            throw new BusinessException(
                    ErrorCode.SELLER_REQUIRED
            );
        }

        return member;
    }


    // ==============================
    // 활성 회원 조회
    // ==============================

    private Member findActiveMember(
            Long memberId
    ) {

        Member member =
                memberRepository
                        .findById(memberId)
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.MEMBER_NOT_FOUND
                                )
                        );

        if (member.getStatus()
                != MemberStatus.ACTIVE) {

            throw new BusinessException(
                    ErrorCode.INACTIVE_MEMBER
            );
        }

        return member;
    }


    // ==============================
    // 소비자 예약 소유권 검증
    // ==============================

    private void validateConsumerOwnership(
            Reservation reservation,
            Long memberId
    ) {

        if (!reservation.isOwnedBy(memberId)) {

            throw new BusinessException(
                    ErrorCode.PICKUP_ACCESS_DENIED
            );
        }
    }


    // ==============================
    // 판매자 예약 소유권 검증
    // ==============================

    private void validateSellerOwnership(
            Reservation reservation,
            Long memberId
    ) {

        if (!reservation.isOwnedBySeller(memberId)) {

            throw new BusinessException(
                    ErrorCode.PICKUP_ACCESS_DENIED
            );
        }
    }
}