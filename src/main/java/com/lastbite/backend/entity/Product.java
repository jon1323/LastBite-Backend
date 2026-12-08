package com.lastbite.backend.entity;

import com.lastbite.backend.entity.enums.ProductStatus;
import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;

import jakarta.persistence.*;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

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

    @Builder.Default
    @Column(nullable = false)
    private int stock = 0;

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


    // ==============================
    // 상품 정보 조회
    // ==============================

    @Transient
    public int getDiscountRate() {

        if (originalPrice <= 0) {
            return 0;
        }

        return (int) Math.round(
                (1.0 - (double) discountPrice
                        / originalPrice) * 100
        );
    }

    public boolean isOwnedBy(Long memberId) {
        return store.isOwnedBy(memberId);
    }

    public boolean isOnSale() {
        return status == ProductStatus.ON_SALE;
    }

    public boolean isSoldOut() {
        return status == ProductStatus.SOLD_OUT;
    }

    public boolean isHidden() {
        return status == ProductStatus.HIDDEN;
    }

    public boolean isExpired() {

        return status == ProductStatus.EXPIRED
                || !deadline.isAfter(
                LocalDateTime.now(ZoneOffset.UTC)
        );
    }

    public boolean isAvailable() {

        return isOnSale()
                && !isExpired()
                && stock > 0
                && store.isActive()
                && category.isActive();
    }


    // ==============================
    // 상품 정보 수정
    // ==============================

    public void update(
            Category category,
            String name,
            String description,
            int originalPrice,
            int discountPrice,
            int stock,
            LocalDateTime deadline,
            LocalDateTime pickupStartAt,
            LocalDateTime pickupEndAt
    ) {

        if (isHidden()) {
            throw new BusinessException(
                    ErrorCode.PRODUCT_HIDDEN
            );
        }

        if (isExpired()) {
            throw new BusinessException(
                    ErrorCode.PRODUCT_EXPIRED
            );
        }

        validateProductValues(
                originalPrice,
                discountPrice,
                stock,
                deadline,
                pickupStartAt,
                pickupEndAt
        );

        this.category = category;
        this.name = name;
        this.description = description;
        this.originalPrice = originalPrice;
        this.discountPrice = discountPrice;
        this.stock = stock;
        this.deadline = deadline;
        this.pickupStartAt = pickupStartAt;
        this.pickupEndAt = pickupEndAt;

        refreshStatus();
    }


    // ==============================
    // 상품 재고 차감
    // ==============================

    public void decreaseStock(int quantity) {

        if (quantity <= 0) {
            throw new BusinessException(
                    ErrorCode.INVALID_PRODUCT_STOCK
            );
        }

        if (isHidden()) {
            throw new BusinessException(
                    ErrorCode.PRODUCT_HIDDEN
            );
        }

        if (isExpired()) {
            throw new BusinessException(
                    ErrorCode.PRODUCT_EXPIRED
            );
        }

        if (!store.isActive()) {
            throw new BusinessException(
                    ErrorCode.STORE_INACTIVE
            );
        }

        if (!category.isActive()) {
            throw new BusinessException(
                    ErrorCode.CATEGORY_INACTIVE
            );
        }

        if (isSoldOut() || stock == 0) {
            throw new BusinessException(
                    ErrorCode.PRODUCT_SOLD_OUT
            );
        }

        if (stock < quantity) {
            throw new BusinessException(
                    ErrorCode.INVALID_PRODUCT_STOCK
            );
        }

        this.stock -= quantity;

        refreshStatus();
    }


    // ==============================
    // 상품 재고 복구
    // ==============================

    public void increaseStock(int quantity) {

        if (quantity <= 0
                || quantity > Integer.MAX_VALUE - stock) {

            throw new BusinessException(
                    ErrorCode.INVALID_PRODUCT_STOCK
            );
        }

        this.stock += quantity;

        refreshStatus();
    }


    // ==============================
    // 상품 판매 중단
    // ==============================

    public void hide() {

        if (isHidden()) {
            throw new BusinessException(
                    ErrorCode.PRODUCT_HIDDEN
            );
        }

        this.status = ProductStatus.HIDDEN;
    }


    // ==============================
    // 상품 판매 마감
    // ==============================

    public void expire() {

        if (!isHidden() && isExpired()) {
            this.status = ProductStatus.EXPIRED;
        }
    }


    // ==============================
    // 상품 상태 갱신
    // ==============================

    public void refreshStatus() {

        if (status == ProductStatus.HIDDEN
                || status == ProductStatus.EXPIRED) {
            return;
        }

        if (isExpired()) {

            this.status = ProductStatus.EXPIRED;

        } else if (stock == 0) {

            this.status = ProductStatus.SOLD_OUT;

        } else {

            this.status = ProductStatus.ON_SALE;
        }
    }


    // ==============================
    // 상품 데이터 유효성 검증
    // ==============================

    public static void validateProductValues(
            int originalPrice,
            int discountPrice,
            int stock,
            LocalDateTime deadline,
            LocalDateTime pickupStartAt,
            LocalDateTime pickupEndAt
    ) {

        // 가격 검증
        if (originalPrice <= 0
                || discountPrice <= 0
                || discountPrice >= originalPrice) {

            throw new BusinessException(
                    ErrorCode.INVALID_PRODUCT_PRICE
            );
        }

        // 재고 검증
        if (stock < 0) {

            throw new BusinessException(
                    ErrorCode.INVALID_PRODUCT_STOCK
            );
        }

        // 시간 필수값 검증
        if (deadline == null
                || pickupStartAt == null
                || pickupEndAt == null) {

            throw new BusinessException(
                    ErrorCode.INVALID_PRODUCT_TIME
            );
        }

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        // 예약 마감 시간 검증
        if (!deadline.isAfter(now)) {

            throw new BusinessException(
                    ErrorCode.INVALID_PRODUCT_TIME
            );
        }

        // 픽업 종료 시간 검증
        if (!pickupEndAt.isAfter(now)) {

            throw new BusinessException(
                    ErrorCode.INVALID_PRODUCT_TIME
            );
        }

        // 픽업 시작 및 종료 시간 검증
        if (!pickupStartAt.isBefore(pickupEndAt)) {

            throw new BusinessException(
                    ErrorCode.INVALID_PRODUCT_TIME
            );
        }

        // 예약 마감 시간은 픽업 종료 시간 이후일 수 없음
        if (deadline.isAfter(pickupEndAt)) {

            throw new BusinessException(
                    ErrorCode.INVALID_PRODUCT_TIME
            );
        }
    }
}