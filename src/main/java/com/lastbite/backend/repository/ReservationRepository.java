package com.lastbite.backend.repository;

import com.lastbite.backend.entity.Reservation;
import com.lastbite.backend.entity.enums.ReservationStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository
        extends JpaRepository<Reservation, Long> {


    // ==============================
    // 예약 번호 조회
    // ==============================

    Optional<Reservation> findByReservationNumber(
            String reservationNumber
    );

    boolean existsByReservationNumber(
            String reservationNumber
    );


    // ==============================
    // 소비자 예약 조회
    // ==============================

    List<Reservation> findByMember_IdOrderByReservedAtDesc(
            Long memberId
    );

    List<Reservation>
    findByMember_IdAndStatusOrderByReservedAtDesc(
            Long memberId,
            ReservationStatus status
    );

    Optional<Reservation> findByIdAndMember_Id(
            Long reservationId,
            Long memberId
    );


    // ==============================
    // 상품별 예약 조회
    // ==============================

    List<Reservation> findByProduct_IdOrderByReservedAtDesc(
            Long productId
    );

    boolean existsByProduct_IdAndStatus(
            Long productId,
            ReservationStatus status
    );

    long countByProduct_IdAndStatus(
            Long productId,
            ReservationStatus status
    );


    // ==============================
    // 매장별 예약 조회
    // ==============================

    List<Reservation>
    findByProduct_Store_IdOrderByReservedAtDesc(
            Long storeId
    );


    // ==============================
    // 판매자 예약 조회
    // ==============================

    List<Reservation>
    findByProduct_Store_Member_IdOrderByReservedAtDesc(
            Long memberId
    );

    List<Reservation>
    findByProduct_Store_Member_IdAndStatusOrderByReservedAtDesc(
            Long memberId,
            ReservationStatus status
    );

    Optional<Reservation>
    findByIdAndProduct_Store_Member_Id(
            Long reservationId,
            Long memberId
    );


    // ==============================
    // 예약에 연결된 상품 ID 조회
    // ==============================

    @Query("""
            SELECT r.product.id
            FROM Reservation r
            WHERE r.id = :reservationId
            """)
    Optional<Long> findProductIdByReservationId(
            @Param("reservationId") Long reservationId
    );


    // ==============================
    // 예약 비관적 잠금
    // ==============================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM Reservation r
            WHERE r.id = :id
            """)
    Optional<Reservation> findByIdForUpdate(
            @Param("id") Long id
    );


    // ==============================
    // 미수령 처리 대상 예약 조회
    // ==============================

    @Query("""
            SELECT r.id
            FROM Reservation r
            WHERE r.status = :status
              AND r.product.pickupEndAt <= :now
            ORDER BY r.id ASC
            """)
    List<Long> findExpiredReservationIds(

            @Param("status")
            ReservationStatus status,

            @Param("now")
            LocalDateTime now
    );

    boolean existsByIdAndMember_Id(
            Long reservationId,
            Long memberId
    );
}