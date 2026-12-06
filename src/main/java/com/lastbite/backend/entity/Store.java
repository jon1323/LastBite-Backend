package com.lastbite.backend.entity;

import com.lastbite.backend.entity.enums.StoreStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "store")
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Store extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(name = "detail_address", length = 100)
    private String detailAddress;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(nullable = false, length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private StoreStatus status = StoreStatus.ACTIVE;


    // 매장 정보 수정
    public void update(
            String name,
            String description,
            String address,
            String detailAddress,
            BigDecimal latitude,
            BigDecimal longitude,
            String phone
    ) {
        this.name = name;
        this.description = description;
        this.address = address;
        this.detailAddress = detailAddress;
        this.latitude = latitude;
        this.longitude = longitude;
        this.phone = phone;
    }

    // 매장 비활성화
    public void deactivate() {
        this.status = StoreStatus.INACTIVE;
    }

    // 매장 활성 상태 확인
    public boolean isActive() {
        return this.status == StoreStatus.ACTIVE;
    }

    // 매장 비활성 상태 확인
    public boolean isInactive() {
        return this.status == StoreStatus.INACTIVE;
    }

    // 매장 소유자 확인
    public boolean isOwnedBy(Long memberId) {
        return memberId != null
                && this.member.getId().equals(memberId);
    }
}