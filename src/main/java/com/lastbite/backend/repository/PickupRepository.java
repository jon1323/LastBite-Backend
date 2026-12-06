package com.lastbite.backend.repository;

import com.lastbite.backend.entity.Pickup;
import com.lastbite.backend.entity.enums.PickupStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PickupRepository
        extends JpaRepository<Pickup, Long> {


    // ==============================
    // 예약별 픽업 조회
    // ==============================

    Optional<Pickup> findByReservation_Id(
            Long reservationId
    );

    boolean existsByReservation_Id(
            Long reservationId
    );


    // ==============================
    // 픽업 상태별 조회
    // ==============================

    List<Pickup> findByStatus(
            PickupStatus status
    );


    // ==============================
    // 소비자 픽업 조회
    // ==============================

    List<Pickup> findByReservation_Member_Id(
            Long memberId
    );


    // ==============================
    // 매장별 픽업 조회
    // ==============================

    List<Pickup> findByReservation_Product_Store_Id(
            Long storeId
    );


    // ==============================
    // 판매자 픽업 조회
    // ==============================

    List<Pickup>
    findByReservation_Product_Store_Member_Id(
            Long memberId
    );


    // ==============================
    // 픽업 비관적 잠금
    // ==============================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM Pickup p
            WHERE p.id = :id
            """)
    Optional<Pickup> findByIdForUpdate(
            @Param("id") Long id
    );


    // ==============================
    // 예약 ID 기반 픽업 비관적 잠금
    // ==============================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM Pickup p
            WHERE p.reservation.id = :reservationId
            """)
    Optional<Pickup> findByReservationIdForUpdate(
            @Param("reservationId") Long reservationId
    );
}