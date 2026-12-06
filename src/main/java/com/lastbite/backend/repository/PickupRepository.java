package com.lastbite.backend.repository;

import com.lastbite.backend.entity.Pickup;
import com.lastbite.backend.entity.enums.PickupStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PickupRepository
        extends JpaRepository<Pickup, Long> {

    Optional<Pickup> findByReservation_Id(
            Long reservationId
    );

    boolean existsByReservation_Id(
            Long reservationId
    );

    List<Pickup> findByStatus(
            PickupStatus status
    );

    List<Pickup> findByReservation_Member_Id(
            Long memberId
    );

    List<Pickup> findByReservation_Product_Store_Id(
            Long storeId
    );
}