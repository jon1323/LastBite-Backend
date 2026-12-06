package com.lastbite.backend.entity;

import com.lastbite.backend.entity.enums.PickupStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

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
    @JoinColumn(name = "reservation_id",
            nullable = false,
            unique = true)
    private Reservation reservation;

    @Column(name = "verification_code",
            nullable = false,
            length = 255)
    private String verificationCode;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PickupStatus status = PickupStatus.PENDING;

    @Column(name = "picked_up_at")
    private LocalDateTime pickedUpAt;
}