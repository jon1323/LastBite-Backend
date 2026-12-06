package com.lastbite.backend.service;

import com.lastbite.backend.dto.reservation.ReservationCreateRequest;
import com.lastbite.backend.dto.reservation.ReservationResponse;

import com.lastbite.backend.entity.Member;
import com.lastbite.backend.entity.Product;
import com.lastbite.backend.entity.Reservation;
import com.lastbite.backend.entity.Pickup;

import com.lastbite.backend.entity.enums.MemberRole;
import com.lastbite.backend.entity.enums.MemberStatus;
import com.lastbite.backend.entity.enums.ReservationStatus;
import com.lastbite.backend.entity.enums.PickupStatus;

import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;

import com.lastbite.backend.repository.MemberRepository;
import com.lastbite.backend.repository.ProductRepository;
import com.lastbite.backend.repository.ReservationRepository;
import com.lastbite.backend.repository.PickupRepository;
import com.lastbite.backend.repository.ProductImageRepository;

import com.lastbite.backend.util.ReservationNumberGenerator;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;


@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReservationService {

    private final MemberRepository memberRepository;
    private final ProductRepository productRepository;
    private final ReservationRepository reservationRepository;
    private final PickupRepository pickupRepository;
    private final ProductImageRepository productImageRepository;

    private final S3Service s3Service;
    private final PlatformTransactionManager transactionManager;

    @Value("${scheduler.reservation-expiration.enabled:true}")
    private boolean reservationExpirationEnabled;

    private static final int MAX_NUMBER_GENERATION_ATTEMPTS = 5;


    // ==============================
    // 미수령 예약 자동 처리
    // ==============================

    @Scheduled(
            fixedDelayString =
                    "${scheduler.reservation-expiration.fixed-delay:60000}",
            initialDelay = 20000
    )
    @Transactional(
            propagation =
                    org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED
    )
    public void expireReservationsAutomatically() {

        if (!reservationExpirationEnabled) {

            return;
        }

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        List<Long> reservationIds =
                reservationRepository.findExpiredReservationIds(

                        ReservationStatus.CONFIRMED,

                        now
                );

        if (reservationIds.isEmpty()) {

            return;
        }

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED
        );

        transactionTemplate.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );

        int expiredCount = 0;

        for (Long reservationId : reservationIds) {

            try {

                Boolean expired =
                        transactionTemplate.execute(status -> {

                            // 상품 ID 조회

                            Long productId =
                                    reservationRepository
                                            .findProductIdByReservationId(
                                                    reservationId
                                            )
                                            .orElse(null);

                            if (productId == null) {

                                return false;
                            }

                            // 상품 비관적 잠금

                            Product product =
                                    findProductForUpdate(productId);

                            // 예약 비관적 잠금

                            Reservation reservation =
                                    reservationRepository
                                            .findByIdForUpdate(
                                                    reservationId
                                            )
                                            .orElse(null);

                            if (reservation == null
                                    || !reservation.isConfirmed()) {

                                return false;
                            }

                            LocalDateTime currentTime =
                                    LocalDateTime.now(
                                            ZoneOffset.UTC
                                    );

                            // 픽업 종료 시간 재검증

                            if (currentTime.isBefore(
                                    product.getPickupEndAt()
                            )) {

                                return false;
                            }

                            // 픽업 비관적 잠금

                            Pickup pickup =
                                    pickupRepository
                                            .findByReservationIdForUpdate(
                                                    reservationId
                                            )
                                            .orElseThrow(() ->
                                                    new BusinessException(
                                                            ErrorCode.PICKUP_NOT_FOUND
                                                    )
                                            );

                            // 예약 미수령 처리

                            reservation.markNoShow();

                            // 픽업 만료 및 QR 무효화

                            pickup.expire();

                            // 변경 사항 반영

                            reservationRepository.flush();

                            return true;
                        });

                if (Boolean.TRUE.equals(expired)) {

                    expiredCount++;
                }

            } catch (Exception e) {

                log.error(
                        "미수령 예약 자동 처리 실패. reservationId={}",
                        reservationId,
                        e
                );
            }
        }

        if (expiredCount > 0) {

            log.info(
                    "미수령 예약 자동 처리 완료. count={}",
                    expiredCount
            );
        }
    }

    // ==============================
    // 상품 예약 생성
    // ==============================

    @Transactional(
            isolation = Isolation.READ_COMMITTED
    )
    public ReservationResponse createReservation(
            Long memberId,
            ReservationCreateRequest request
    ) {

        // 1. 소비자 회원 검증

        Member member = validateConsumer(memberId);

        if (request.quantity() == null
                || request.quantity() <= 0) {

            throw new BusinessException(
                    ErrorCode.INVALID_RESERVATION_QUANTITY
            );
        }

        // 2. 고유 예약 번호 생성

        String reservationNumber =
                generateUniqueReservationNumber();

        // 3. 상품 조회 및 비관적 잠금

        Product product =
                findProductForUpdate(
                        request.productId()
                );

        // 4. 상품 판매 상태 검증

        validateProductAvailability(
                product,
                request.quantity()
        );

        // 5. 예약 금액 계산

        int quantity = request.quantity();

        int unitPrice =
                product.getDiscountPrice();

        Reservation.validateReservationValues(
                quantity,
                unitPrice
        );

        int totalPrice =
                Reservation.calculateTotalPrice(
                        quantity,
                        unitPrice
                );

        // 6. 상품 재고 차감

        product.decreaseStock(quantity);

        // 7. 예약 정보 생성

        Reservation reservation =
                Reservation.builder()

                        .member(member)

                        .product(product)

                        .reservationNumber(
                                reservationNumber
                        )

                        .quantity(quantity)

                        .unitPrice(unitPrice)

                        .totalPrice(totalPrice)

                        .status(
                                ReservationStatus.CONFIRMED
                        )

                        .build();

        Reservation savedReservation =
                reservationRepository.saveAndFlush(
                        reservation
                );

        // 8. 픽업 정보 생성
        // QR 토큰은 소비자의 발급 요청 시 생성

        Pickup pickup =
                Pickup.builder()

                        .reservation(savedReservation)

                        .status(PickupStatus.PENDING)

                        .build();

        Pickup savedPickup =
                pickupRepository.saveAndFlush(
                        pickup
                );

        // 9. 예약 결과 반환

        return toResponse(
                savedReservation,
                savedPickup
        );
    }


    // ==============================
    // 소비자 예약 목록 조회
    // ==============================

    public List<ReservationResponse> getMyReservations(
            Long memberId,
            ReservationStatus status
    ) {

        validateConsumer(memberId);

        List<Reservation> reservations;

        if (status == null) {

            reservations =
                    reservationRepository
                            .findByMember_IdOrderByReservedAtDesc(
                                    memberId
                            );

        } else {

            reservations =
                    reservationRepository
                            .findByMember_IdAndStatusOrderByReservedAtDesc(
                                    memberId,
                                    status
                            );
        }

        return reservations.stream()
                .map(this::toResponse)
                .toList();
    }


    // ==============================
    // 소비자 예약 상세 조회
    // ==============================

    public ReservationResponse getMyReservation(
            Long memberId,
            Long reservationId
    ) {

        validateConsumer(memberId);

        Reservation reservation =
                findReservation(reservationId);

        validateConsumerOwnership(
                reservation,
                memberId
        );

        return toResponse(reservation);
    }


    // ==============================
    // 판매자 예약 목록 조회
    // ==============================

    public List<ReservationResponse> getSellerReservations(
            Long memberId,
            ReservationStatus status
    ) {

        validateSeller(memberId);

        List<Reservation> reservations;

        if (status == null) {

            reservations =
                    reservationRepository
                            .findByProduct_Store_Member_IdOrderByReservedAtDesc(
                                    memberId
                            );

        } else {

            reservations =
                    reservationRepository
                            .findByProduct_Store_Member_IdAndStatusOrderByReservedAtDesc(
                                    memberId,
                                    status
                            );
        }

        return reservations.stream()
                .map(this::toResponse)
                .toList();
    }


    // ==============================
    // 판매자 예약 상세 조회
    // ==============================

    public ReservationResponse getSellerReservation(
            Long memberId,
            Long reservationId
    ) {

        validateSeller(memberId);

        Reservation reservation =
                findReservation(reservationId);

        validateSellerOwnership(
                reservation,
                memberId
        );

        return toResponse(reservation);
    }


    // ==============================
    // 예약 취소 및 재고 복구
    // ==============================

    @Transactional(
            isolation = Isolation.READ_COMMITTED
    )
    public ReservationResponse cancelReservation(
            Long memberId,
            Long reservationId
    ) {

        // 1. 소비자 회원 검증

        validateConsumer(memberId);

        // 2. 예약 소유권 사전 확인
        // Entity를 미리 조회하지 않아
        // 영속성 컨텍스트의 이전 상태 사용 방지

        if (!reservationRepository.existsByIdAndMember_Id(
                reservationId,
                memberId
        )) {

            throw new BusinessException(
                    ErrorCode.RESERVATION_NOT_FOUND
            );
        }

        // 3. 예약에 연결된 상품 ID 조회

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

        // 4. 상품 비관적 잠금

        Product product =
                findProductForUpdate(productId);

        // 5. 예약 비관적 잠금

        Reservation reservation =
                reservationRepository
                        .findByIdForUpdate(
                                reservationId
                        )
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.RESERVATION_NOT_FOUND
                                )
                        );

        // 잠금 획득 이후 소유권 재검증

        validateConsumerOwnership(
                reservation,
                memberId
        );

        // 6. 픽업 정보 비관적 잠금

        Pickup pickup =
                pickupRepository
                        .findByReservationIdForUpdate(
                                reservationId
                        )
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.PICKUP_NOT_FOUND
                                )
                        );

        // 7. 예약 취소

        reservation.cancel();

        // 8. 상품 재고 복구

        product.increaseStock(
                reservation.getQuantity()
        );

        // 9. 픽업 취소 및 QR 토큰 무효화

        pickup.cancel();

        // 10. 변경 사항 반영

        reservationRepository.flush();

        // 11. 취소 결과 반환

        return toResponse(
                reservation,
                pickup
        );
    }


    // ==============================
    // 상품 판매 가능 상태 검증
    // ==============================

    private void validateProductAvailability(
            Product product,
            int quantity
    ) {

        if (quantity <= 0) {

            throw new BusinessException(
                    ErrorCode.INVALID_RESERVATION_QUANTITY
            );
        }

        if (!product.getStore().isActive()) {

            throw new BusinessException(
                    ErrorCode.STORE_INACTIVE
            );
        }

        if (!product.getCategory().isActive()) {

            throw new BusinessException(
                    ErrorCode.CATEGORY_INACTIVE
            );
        }

        if (product.isHidden()) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_HIDDEN
            );
        }

        if (product.isExpired()) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_EXPIRED
            );
        }

        if (product.isSoldOut()
                || product.getStock() <= 0) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_SOLD_OUT
            );
        }

        if (!product.isOnSale()) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_NOT_FOUND
            );
        }

        if (product.getStock() < quantity) {

            throw new BusinessException(
                    ErrorCode.INSUFFICIENT_STOCK
            );
        }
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
    // 상품 비관적 잠금 조회
    // ==============================

    private Product findProductForUpdate(
            Long productId
    ) {

        return productRepository
                .findByIdForUpdate(productId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.PRODUCT_NOT_FOUND
                        )
                );
    }


    // ==============================
    // 예약 조회
    // ==============================

    private Reservation findReservation(
            Long reservationId
    ) {

        return reservationRepository
                .findById(reservationId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.RESERVATION_NOT_FOUND
                        )
                );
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
                    ErrorCode.RESERVATION_ACCESS_DENIED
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
                    ErrorCode.RESERVATION_ACCESS_DENIED
            );
        }
    }


    // ==============================
    // 고유 예약 번호 생성
    // ==============================

    private String generateUniqueReservationNumber() {

        for (
                int i = 0;
                i < MAX_NUMBER_GENERATION_ATTEMPTS;
                i++
        ) {

            String reservationNumber =
                    ReservationNumberGenerator.generate();

            if (!reservationRepository
                    .existsByReservationNumber(
                            reservationNumber
                    )) {

                return reservationNumber;
            }
        }

        throw new BusinessException(
                ErrorCode.RESERVATION_NUMBER_GENERATION_FAILED
        );
    }


    // ==============================
    // 일반 예약 응답 생성
    // ==============================

    private ReservationResponse toResponse(
            Reservation reservation
    ) {

        Pickup pickup =
                pickupRepository
                        .findByReservation_Id(
                                reservation.getId()
                        )
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.PICKUP_NOT_FOUND
                                )
                        );

        return toResponse(
                reservation,
                pickup
        );
    }


    // ==============================
    // 픽업 정보를 포함한 예약 응답
    // ==============================

    private ReservationResponse toResponse(
            Reservation reservation,
            Pickup pickup
    ) {

        List<String> imageUrls =
                productImageRepository
                        .findFirstByProduct_IdOrderBySortOrderAsc(
                                reservation
                                        .getProduct()
                                        .getId()
                        )
                        .map(image ->
                                List.of(
                                        s3Service.generatePresignedUrl(
                                                image.getObjectKey()
                                        )
                                )
                        )
                        .orElseGet(List::of);

        OffsetDateTime pickedUpAt =
                pickup.getPickedUpAt() == null

                        ? null

                        : pickup.getPickedUpAt()
                        .atOffset(ZoneOffset.UTC);

        return ReservationResponse.from(

                reservation,

                pickup.getStatus(),

                imageUrls,

                pickedUpAt
        );
    }
}