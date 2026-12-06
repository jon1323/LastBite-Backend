package com.lastbite.backend.service;

import com.lastbite.backend.dto.product.ProductCreateRequest;
import com.lastbite.backend.dto.product.ProductUpdateRequest;
import com.lastbite.backend.dto.product.ProductResponse;
import com.lastbite.backend.dto.product.ProductSearchRequest;

import com.lastbite.backend.entity.Member;
import com.lastbite.backend.entity.Store;
import com.lastbite.backend.entity.Category;
import com.lastbite.backend.entity.Product;

import com.lastbite.backend.entity.enums.MemberRole;
import com.lastbite.backend.entity.enums.MemberStatus;
import com.lastbite.backend.entity.enums.ProductStatus;
import com.lastbite.backend.entity.enums.StoreStatus;
import com.lastbite.backend.entity.enums.ReservationStatus;
import com.lastbite.backend.entity.enums.ProductSortType;

import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;

import com.lastbite.backend.repository.ProductRepository;
import com.lastbite.backend.repository.StoreRepository;
import com.lastbite.backend.repository.CategoryRepository;
import com.lastbite.backend.repository.MemberRepository;
import com.lastbite.backend.repository.ReservationRepository;
import com.lastbite.backend.repository.ProductImageRepository;

import com.lastbite.backend.util.DistanceCalculator;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final StoreRepository storeRepository;
    private final CategoryRepository categoryRepository;
    private final MemberRepository memberRepository;
    private final ReservationRepository reservationRepository;
    private final ProductImageRepository productImageRepository;
    private final S3Service s3Service;
    private final PlatformTransactionManager transactionManager;

    @Value("${scheduler.product-expiration.enabled:true}")
    private boolean productExpirationEnabled;


    // ==============================
    // 상품 판매 마감 자동 처리
    // ==============================

    @Scheduled(
            fixedDelayString =
                    "${scheduler.product-expiration.fixed-delay:60000}",
            initialDelay = 10000
    )
    @Transactional(
            propagation =
                    org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED
    )
    public void expireProductsAutomatically() {

        if (!productExpirationEnabled) {

            return;
        }

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        List<Long> productIds =
                productRepository.findExpiredProductIds(

                        List.of(
                                ProductStatus.ON_SALE,
                                ProductStatus.SOLD_OUT
                        ),

                        now
                );

        if (productIds.isEmpty()) {

            return;
        }

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED
        );

        transactionTemplate.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );

        int expiredCount = 0;

        for (Long productId : productIds) {

            try {

                Boolean expired =
                        transactionTemplate.execute(status -> {

                            Product product =
                                    productRepository
                                            .findByIdForUpdate(productId)
                                            .orElse(null);

                            if (product == null) {

                                return false;
                            }

                            if (!product.isOnSale()
                                    && !product.isSoldOut()) {

                                return false;
                            }

                            if (!product.isExpired()) {

                                return false;
                            }

                            product.expire();

                            productRepository.flush();

                            return true;
                        });

                if (Boolean.TRUE.equals(expired)) {

                    expiredCount++;
                }

            } catch (Exception e) {

                log.error(
                        "상품 자동 마감 처리 실패. productId={}",
                        productId,
                        e
                );
            }
        }

        if (expiredCount > 0) {

            log.info(
                    "상품 자동 마감 처리 완료. count={}",
                    expiredCount
            );
        }
    }

    // ==============================
    // 상품 등록
    // ==============================

    @Transactional
    public ProductResponse createProduct(
            Long memberId,
            ProductCreateRequest request
    ) {

        validateSeller(memberId);

        Store store = storeRepository
                .findById(request.storeId())
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.STORE_NOT_FOUND
                        )
                );

        validateStoreOwnership(store, memberId);

        if (!store.isActive()) {

            throw new BusinessException(
                    ErrorCode.STORE_INACTIVE
            );
        }

        Category category =
                findActiveCategory(
                        request.categoryId()
                );

        LocalDateTime deadline =
                toUtc(request.deadline());

        LocalDateTime pickupStartAt =
                toUtc(request.pickupStartAt());

        LocalDateTime pickupEndAt =
                toUtc(request.pickupEndAt());

        if (request.stock() <= 0) {

            throw new BusinessException(
                    ErrorCode.INVALID_PRODUCT_STOCK
            );
        }

        Product.validateProductValues(
                request.originalPrice(),
                request.discountPrice(),
                request.stock(),
                deadline,
                pickupStartAt,
                pickupEndAt
        );

        Product product = Product.builder()

                .store(store)

                .category(category)

                .name(request.name().trim())

                .description(
                        trimToNull(request.description())
                )

                .originalPrice(
                        request.originalPrice()
                )

                .discountPrice(
                        request.discountPrice()
                )

                .stock(request.stock())

                .deadline(deadline)

                .pickupStartAt(pickupStartAt)

                .pickupEndAt(pickupEndAt)

                .status(ProductStatus.ON_SALE)

                .build();

        Product savedProduct =
                productRepository.saveAndFlush(product);

        return toResponse(savedProduct);
    }


    // ==============================
    // 소비자 상품 상세 조회
    // ==============================

    public ProductResponse getProduct(
            Long productId
    ) {

        Product product = findProduct(productId);

        if (!product.isAvailable()) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_NOT_FOUND
            );
        }

        return toResponse(product);
    }


    // ==============================
    // 소비자 상품 목록 조회 및 검색
    // ==============================

    public List<ProductResponse> searchProducts(
            ProductSearchRequest request
    ) {

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        List<Product> products;

        // 위치 기반 검색
        if (request.hasLocation()) {

            DistanceCalculator.BoundingBox bounds =
                    DistanceCalculator.calculateBoundingBox(
                            request.latitude(),
                            request.longitude(),
                            request.radiusKm()
                    );

            products =
                    productRepository
                            .searchNearbyAvailableProducts(

                                    ProductStatus.ON_SALE,

                                    StoreStatus.ACTIVE,

                                    now,

                                    request.category(),

                                    request.keyword(),

                                    bounds.minLatitude(),

                                    bounds.maxLatitude(),

                                    bounds.minLongitude(),

                                    bounds.maxLongitude(),

                                    bounds.crossesDateLine()
                            );

        } else {

            // 위치 정보가 없는 경우
            products =
                    productRepository
                            .searchAvailableProducts(

                                    ProductStatus.ON_SALE,

                                    StoreStatus.ACTIVE,

                                    now,

                                    request.category(),

                                    request.keyword()
                            );
        }

        List<ProductSearchResult> results =
                new ArrayList<>();

        for (Product product : products) {

            // 판매 가능 상태 재확인
            if (!product.isAvailable()) {
                continue;
            }

            Double distanceKm = null;

            // 실제 거리 계산
            if (request.hasLocation()) {

                distanceKm =
                        DistanceCalculator.calculateDistanceKm(

                                request.latitude(),

                                request.longitude(),

                                product.getStore()
                                        .getLatitude()
                                        .doubleValue(),

                                product.getStore()
                                        .getLongitude()
                                        .doubleValue()
                        );

                // 검색 반경 밖의 상품 제외
                if (distanceKm > request.radiusKm()) {
                    continue;
                }
            }

            results.add(
                    new ProductSearchResult(
                            product,
                            distanceKm
                    )
            );
        }

        // 검색 결과 정렬
        results.sort(
                getSearchComparator(request.sort())
        );

        // 상품 응답 및 이미지 URL 생성
        return results.stream()
                .map(result ->
                        toSearchResponse(
                                result.product(),
                                result.distanceKm()
                        )
                )
                .toList();
    }


    // ==============================
    // 판매자 전체 상품 조회
    // ==============================

    public List<ProductResponse> getMyProducts(
            Long memberId
    ) {

        validateSeller(memberId);

        return productRepository
                .findByStore_Member_IdOrderByCreatedAtDesc(
                        memberId
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }


    // ==============================
    // 판매자 상품 상세 조회
    // ==============================

    public ProductResponse getMyProduct(
            Long memberId,
            Long productId
    ) {

        validateSeller(memberId);

        Product product = findProduct(productId);

        validateProductOwnership(
                product,
                memberId
        );

        return toResponse(product);
    }


    // ==============================
    // 특정 매장의 판매 가능 상품 조회
    // ==============================

    public List<ProductResponse> getStoreProducts(
            Long storeId
    ) {

        Store store = storeRepository
                .findById(storeId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.STORE_NOT_FOUND
                        )
                );

        if (!store.isActive()) {

            throw new BusinessException(
                    ErrorCode.STORE_NOT_FOUND
            );
        }

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        return productRepository
                .findByStore_IdAndStatusAndStockGreaterThanAndDeadlineAfterOrderByCreatedAtDesc(

                        storeId,

                        ProductStatus.ON_SALE,

                        0,

                        now
                )
                .stream()
                .filter(Product::isAvailable)
                .map(this::toResponse)
                .toList();
    }


    // ==============================
    // 상품 수정
    // ==============================

    @Transactional(
            isolation = Isolation.READ_COMMITTED
    )
    public ProductResponse updateProduct(
            Long memberId,
            Long productId,
            ProductUpdateRequest request
    ) {

        validateSeller(memberId);

        Product product =
                findProductForUpdate(productId);

        validateProductOwnership(
                product,
                memberId
        );

        if (!product.getStore().isActive()) {

            throw new BusinessException(
                    ErrorCode.STORE_INACTIVE
            );
        }

        validateNoActiveReservations(productId);

        Category category =
                findActiveCategory(
                        request.categoryId()
                );

        LocalDateTime deadline =
                toUtc(request.deadline());

        LocalDateTime pickupStartAt =
                toUtc(request.pickupStartAt());

        LocalDateTime pickupEndAt =
                toUtc(request.pickupEndAt());

        product.update(

                category,

                request.name().trim(),

                trimToNull(request.description()),

                request.originalPrice(),

                request.discountPrice(),

                request.stock(),

                deadline,

                pickupStartAt,

                pickupEndAt
        );

        productRepository.flush();

        return toResponse(product);
    }


    // ==============================
    // 상품 판매 중단
    // ==============================

    @Transactional(
            isolation = Isolation.READ_COMMITTED
    )
    public void hideProduct(
            Long memberId,
            Long productId
    ) {

        validateSeller(memberId);

        Product product =
                findProductForUpdate(productId);

        validateProductOwnership(
                product,
                memberId
        );

        validateNoActiveReservations(productId);

        product.hide();
    }


    // ==============================
    // 상품 검색 결과 정렬
    // ==============================

    private Comparator<ProductSearchResult>
    getSearchComparator(ProductSortType sortType) {

        Comparator<ProductSearchResult> comparator =
                switch (sortType) {

                    // 가까운 거리순
                    case DISTANCE ->
                            Comparator.comparing(
                                    ProductSearchResult::distanceKm,
                                    Comparator.nullsLast(
                                            Comparator.naturalOrder()
                                    )
                            );

                    // 마감 임박순
                    case DEADLINE ->
                            Comparator.comparing(
                                    result ->
                                            result.product()
                                                    .getDeadline()
                            );

                    // 할인율 높은 순
                    case DISCOUNT_RATE ->
                            Comparator.comparingInt(
                                    (ProductSearchResult result) ->
                                            result.product()
                                                    .getDiscountRate()
                            ).reversed();

                    // 최신 등록순
                    case LATEST ->
                            Comparator.comparing(
                                    (ProductSearchResult result) ->
                                            result.product()
                                                    .getCreatedAt()
                            ).reversed();
                };

        // 정렬 기준이 같으면 상품 ID 내림차순
        return comparator.thenComparing(
                result -> result.product().getId(),
                Comparator.reverseOrder()
        );
    }


    // ==============================
    // 상품 조회
    // ==============================

    private Product findProduct(
            Long productId
    ) {

        return productRepository
                .findById(productId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.PRODUCT_NOT_FOUND
                        )
                );
    }


    // ==============================
    // 상품 조회 및 비관적 잠금
    // ==============================

    private Product findProductForUpdate(
            Long productId
    ) {

        return productRepository
                .findByIdForUpdate(productId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.PRODUCT_NOT_FOUND
                        )
                );
    }


    // ==============================
    // 판매자 권한 검증
    // ==============================

    private void validateSeller(
            Long memberId
    ) {

        Member member = memberRepository
                .findById(memberId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.MEMBER_NOT_FOUND
                        )
                );

        if (member.getStatus()
                != MemberStatus.ACTIVE) {

            throw new BusinessException(
                    ErrorCode.INACTIVE_MEMBER
            );
        }

        if (member.getRole()
                != MemberRole.SELLER) {

            throw new BusinessException(
                    ErrorCode.SELLER_REQUIRED
            );
        }
    }


    // ==============================
    // 매장 소유권 검증
    // ==============================

    private void validateStoreOwnership(
            Store store,
            Long memberId
    ) {

        if (!store.isOwnedBy(memberId)) {

            throw new BusinessException(
                    ErrorCode.STORE_ACCESS_DENIED
            );
        }
    }


    // ==============================
    // 상품 소유권 검증
    // ==============================

    private void validateProductOwnership(
            Product product,
            Long memberId
    ) {

        if (!product.isOwnedBy(memberId)) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_ACCESS_DENIED
            );
        }
    }


    // ==============================
    // 활성화된 카테고리 조회
    // ==============================

    private Category findActiveCategory(
            Long categoryId
    ) {

        Category category =
                categoryRepository
                        .findById(categoryId)
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.CATEGORY_NOT_FOUND
                                )
                        );

        if (!category.isActive()) {

            throw new BusinessException(
                    ErrorCode.CATEGORY_INACTIVE
            );
        }

        return category;
    }


    // ==============================
    // 진행 중인 예약 검증
    // ==============================

    private void validateNoActiveReservations(
            Long productId
    ) {

        boolean hasActiveReservations =
                reservationRepository
                        .existsByProduct_IdAndStatus(
                                productId,
                                ReservationStatus.CONFIRMED
                        );

        if (hasActiveReservations) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_HAS_ACTIVE_RESERVATIONS
            );
        }
    }


    // ==============================
    // 일반 상품 응답 생성
    // ==============================

    private ProductResponse toResponse(
            Product product
    ) {

        return toSearchResponse(
                product,
                null
        );
    }


    // ==============================
    // 거리 정보를 포함한 상품 응답 생성
    // ==============================

    private ProductResponse toSearchResponse(
            Product product,
            Double distanceKm
    ) {

        List<String> imageUrls =
                productImageRepository
                        .findByProduct_IdOrderBySortOrderAsc(
                                product.getId()
                        )
                        .stream()
                        .map(image ->
                                s3Service.generatePresignedUrl(
                                        image.getObjectKey()
                                )
                        )
                        .toList();

        Double roundedDistance = distanceKm == null
                ? null
                : Math.round(distanceKm * 1000.0)
                / 1000.0;

        return ProductResponse.from(
                product,
                imageUrls,
                roundedDistance
        );
    }


    // ==============================
    // UTC 시간 변환
    // ==============================

    private LocalDateTime toUtc(
            OffsetDateTime dateTime
    ) {

        return dateTime
                .withOffsetSameInstant(ZoneOffset.UTC)
                .toLocalDateTime();
    }


    // ==============================
    // 문자열 공백 처리
    // ==============================

    private String trimToNull(
            String value
    ) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }


    // ==============================
    // 내부 상품 검색 결과
    // ==============================

    private record ProductSearchResult(

            Product product,

            Double distanceKm

    ) {
    }
}