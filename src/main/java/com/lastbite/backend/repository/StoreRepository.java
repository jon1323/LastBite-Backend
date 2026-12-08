package com.lastbite.backend.repository;

import com.lastbite.backend.entity.Store;
import com.lastbite.backend.entity.enums.StoreStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.math.BigDecimal;
import org.springframework.data.domain.Pageable;
import java.util.Optional;

public interface StoreRepository
        extends JpaRepository<Store, Long> {

    List<Store> findByMember_Id(Long memberId);

    List<Store> findByStatus(StoreStatus status);

    Optional<Store> findByIdAndMember_Id(
            Long id,
            Long memberId
    );

    boolean existsByIdAndMember_Id(
            Long id,
            Long memberId
    );
    List<Store> findByStatusAndLatitudeBetweenAndLongitudeBetweenOrderByIdAsc(
            StoreStatus status, BigDecimal minLatitude, BigDecimal maxLatitude,
            BigDecimal minLongitude, BigDecimal maxLongitude, Pageable pageable);

}
