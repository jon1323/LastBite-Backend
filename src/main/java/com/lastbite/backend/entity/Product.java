package com.lastbite.backend.entity;

import com.lastbite.backend.entity.enums.ProductStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "product")
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "original_price", nullable = false)
    private int originalPrice;

    @Column(name = "discount_price", nullable = false)
    private int discountPrice;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false)
    private LocalDateTime deadline;

    @Column(name = "pickup_start_at", nullable = false)
    private LocalDateTime pickupStartAt;

    @Column(name = "pickup_end_at", nullable = false)
    private LocalDateTime pickupEndAt;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductStatus status = ProductStatus.ON_SALE;

    @Transient
    public int getDiscountRate() {
        if (originalPrice <= 0) {
            return 0;
        }

        return (int) Math.round(
                (1.0 - (double) discountPrice / originalPrice)
                        * 100
        );
    }
}