package com.lastbite.backend.service;

import com.lastbite.backend.dto.product.ProductImageResponse;

import com.lastbite.backend.entity.Member;
import com.lastbite.backend.entity.Product;
import com.lastbite.backend.entity.ProductImage;

import com.lastbite.backend.entity.enums.MemberRole;
import com.lastbite.backend.entity.enums.MemberStatus;
import com.lastbite.backend.entity.enums.ReservationStatus;

import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;

import com.lastbite.backend.repository.MemberRepository;
import com.lastbite.backend.repository.ProductRepository;
import com.lastbite.backend.repository.ProductImageRepository;
import com.lastbite.backend.repository.ReservationRepository;

import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductImageService {

    private final MemberRepository memberRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ReservationRepository reservationRepository;
    private final S3Service s3Service;

    private static final int MAX_IMAGE_COUNT = 5;


    // 판매자 본인 상품의 이미지 목록 조회
    public List<ProductImageResponse> getImages(Long memberId, Long productId) {
        validateSeller(memberId);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
        validateProductOwnership(product, memberId);
        return productImageRepository.findByProduct_IdOrderBySortOrderAsc(productId)
                .stream()
                .map(image -> ProductImageResponse.from(image,
                        s3Service.generatePresignedUrl(image.getObjectKey())))
                .toList();
    }

    // ==============================
    // 상품 이미지 등록
    // ==============================

    @Transactional(
            isolation = Isolation.READ_COMMITTED
    )
    public ProductImageResponse uploadImage(
            Long memberId,
            Long productId,
            MultipartFile file
    ) {

        validateSeller(memberId);

        Product product =
                findProductForUpdate(productId);

        validateProductOwnership(
                product,
                memberId
        );

        validateProductStatus(product);

        validateNoActiveReservations(productId);

        validateImageCount(productId);

        int sortOrder =
                getNextSortOrder(productId);

        // AWS S3 이미지 업로드
        String objectKey =
                s3Service.uploadImage(file);

        // DB 트랜잭션 실패 시 S3 이미지 정리
        registerUploadRollback(objectKey);

        // 이미지 Entity 생성
        ProductImage productImage =
                ProductImage.builder()
                        .product(product)
                        .objectKey(objectKey)
                        .sortOrder(sortOrder)
                        .build();

        // AWS RDS 이미지 정보 저장
        ProductImage savedImage =
                productImageRepository
                        .saveAndFlush(productImage);

        // 이미지 조회 URL 생성
        String imageUrl =
                s3Service.generatePresignedUrl(
                        objectKey
                );

        return ProductImageResponse.from(
                savedImage,
                imageUrl
        );
    }


    // ==============================
    // 상품 이미지 삭제
    // ==============================

    @Transactional(
            isolation = Isolation.READ_COMMITTED
    )
    public void deleteImage(
            Long memberId,
            Long productId,
            Long imageId
    ) {

        validateSeller(memberId);

        Product product =
                findProductForUpdate(productId);

        validateProductOwnership(
                product,
                memberId
        );

        validateProductStatus(product);

        validateNoActiveReservations(productId);

        ProductImage productImage =
                productImageRepository
                        .findByIdAndProduct_Id(
                                imageId,
                                productId
                        )
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode
                                                .PRODUCT_IMAGE_NOT_FOUND
                                )
                        );

        String objectKey =
                productImage.getObjectKey();

        // AWS RDS 이미지 정보 삭제
        productImageRepository.delete(
                productImage
        );

        productImageRepository.flush();

        // DB Commit 성공 이후 S3 이미지 삭제
        registerDeleteAfterCommit(objectKey);
    }


    // ==============================
    // 판매자 권한 검증
    // ==============================

    private void validateSeller(Long memberId) {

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
    // 상품 조회 및 동시성 제어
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
    // 상품 상태 검증
    // ==============================

    private void validateProductStatus(
            Product product
    ) {

        if (!product.getStore().isActive()) {

            throw new BusinessException(
                    ErrorCode.STORE_INACTIVE
            );
        }

        if (product.isHidden()) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_HIDDEN
            );
        }

        if (product.isExpired()) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_EXPIRED
            );
        }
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
    // 최대 이미지 개수 검증
    // ==============================

    private void validateImageCount(
            Long productId
    ) {

        long imageCount =
                productImageRepository
                        .countByProduct_Id(productId);

        if (imageCount >= MAX_IMAGE_COUNT) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_IMAGE_LIMIT_EXCEEDED
            );
        }
    }


    // ==============================
    // 다음 이미지 정렬 순서 계산
    // ==============================

    private int getNextSortOrder(
            Long productId
    ) {

        return productImageRepository
                .findFirstByProduct_IdOrderBySortOrderDesc(
                        productId
                )
                .map(image ->
                        image.getSortOrder() + 1
                )
                .orElse(0);
    }


    // ==============================
    // 이미지 업로드 롤백 처리
    // ==============================

    private void registerUploadRollback(
            String objectKey
    ) {

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {

                            @Override
                            public void afterCompletion(
                                    int status
                            ) {

                                if (status == STATUS_ROLLED_BACK) {

                                    deleteS3Safely(
                                            objectKey,
                                            "업로드 롤백"
                                    );

                                } else if (
                                        status == STATUS_UNKNOWN
                                ) {

                                    log.error(
                                            "트랜잭션 상태 확인 필요: {}",
                                            objectKey
                                    );
                                }
                            }
                        }
                );
    }


    // ==============================
    // DB Commit 이후 이미지 삭제
    // ==============================

    private void registerDeleteAfterCommit(
            String objectKey
    ) {

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {

                            @Override
                            public void afterCommit() {

                                deleteS3Safely(
                                        objectKey,
                                        "이미지 삭제"
                                );
                            }
                        }
                );
    }


    // ==============================
    // S3 이미지 안전 삭제
    // ==============================

    private void deleteS3Safely(
            String objectKey,
            String reason
    ) {

        try {

            s3Service.deleteImage(objectKey);

            log.info(
                    "S3 이미지 정리 완료: {}, {}",
                    reason,
                    objectKey
            );

        } catch (RuntimeException e) {

            log.error(
                    "S3 이미지 정리 실패: {}, {}",
                    reason,
                    objectKey,
                    e
            );
        }
    }
}