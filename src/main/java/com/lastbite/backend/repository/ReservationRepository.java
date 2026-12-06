package com.lastbite.backend.repository;

import com.lastbite.backend.entity.Reservation;
import com.lastbite.backend.entity.enums.ReservationStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReservationRepository
        extends JpaRepository<Reservation, Long> {

    // ==============================
    // 예약번호 조회
    // ==============================

    Optional<Reservation> findByReservationNumber(
            String reservationNumber
    );

    boolean existsByReservationNumber(
            String reservationNumber
    );


    // ==============================
    // 소비자별 예약 조회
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
    // 상품 및 매장별 예약 조회
    // ==============================

    List<Reservation> findByProduct_IdOrderByReservedAtDesc(
            Long productId
    );

    List<Reservation>
    findByProduct_Store_IdOrderByReservedAtDesc(
            Long storeId
    );


    // ==============================
    // 상품 예약 상태 확인
    // ==============================

    boolean existsByProduct_IdAndStatus(
            Long productId,
            ReservationStatus status
    );

    long countByProduct_IdAndStatus(
            Long productId,
            ReservationStatus status
    );


    // ==============================
    // 예약 동시성 제어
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
}