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

    Optional<Reservation> findByReservationNumber(
            String reservationNumber
    );

    List<Reservation> findByMember_IdOrderByReservedAtDesc(
            Long memberId
    );

    List<Reservation> findByProduct_IdOrderByReservedAtDesc(
            Long productId
    );

    List<Reservation> findByProduct_Store_IdOrderByReservedAtDesc(
            Long storeId
    );

    List<Reservation> findByMember_IdAndStatusOrderByReservedAtDesc(
            Long memberId,
            ReservationStatus status
    );

    Optional<Reservation> findByIdAndMember_Id(
            Long id,
            Long memberId
    );

    boolean existsByReservationNumber(
            String reservationNumber
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Reservation r WHERE r.id = :id")
    Optional<Reservation> findByIdForUpdate(
            @Param("id") Long id
    );
}