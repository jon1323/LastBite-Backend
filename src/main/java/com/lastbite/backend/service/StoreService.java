package com.lastbite.backend.service;

import com.lastbite.backend.dto.address.AddressResponse;
import com.lastbite.backend.dto.address.CoordinateResponse;

import com.lastbite.backend.dto.store.StoreCreateRequest;
import com.lastbite.backend.dto.store.StoreUpdateRequest;
import com.lastbite.backend.dto.store.StoreResponse;

import com.lastbite.backend.entity.Member;
import com.lastbite.backend.entity.Store;

import com.lastbite.backend.entity.enums.MemberRole;
import com.lastbite.backend.entity.enums.MemberStatus;
import com.lastbite.backend.entity.enums.StoreStatus;

import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;

import com.lastbite.backend.repository.MemberRepository;
import com.lastbite.backend.repository.StoreRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.lastbite.backend.repository.ProductRepository;
import com.lastbite.backend.entity.enums.ProductStatus;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StoreService {

    private final StoreRepository storeRepository;
    private final ProductRepository productRepository;
    private final MemberRepository memberRepository;

    private final AddressService addressService;
    private final CoordinateService coordinateService;


    // 1. 매장 등록
    @Transactional
    public StoreResponse createStore(
            Long memberId,
            StoreCreateRequest request
    ) {

        Member member = validateSeller(memberId);


        // 실제 도로명주소 검증
        AddressResponse address =
                addressService.resolveAddress(
                        request.address()
                );


        // 실제 주소 좌표 조회 및 변환
        CoordinateResponse coordinate =
                coordinateService.getCoordinate(address);


        // 매장 정보 생성
        Store store = Store.builder()
                .member(member)
                .name(request.name().trim())
                .description(
                        trimToNull(request.description())
                )
                .address(address.roadAddress())
                .detailAddress(
                        trimToNull(request.detailAddress())
                )
                .latitude(coordinate.latitude())
                .longitude(coordinate.longitude())
                .phone(request.phone().replace("-", ""))
                .status(StoreStatus.ACTIVE)
                .build();


        // 매장 정보 저장
        Store savedStore =
                storeRepository.saveAndFlush(store);

        return StoreResponse.from(savedStore);
    }


    // 2. 매장 상세 조회
    public StoreResponse getStore(Long storeId) {

        Store store = findStore(storeId);

        if (!store.isActive()) {

            throw new BusinessException(
                    ErrorCode.STORE_NOT_FOUND
            );
        }

        return StoreResponse.from(store);
    }


    // 3. 내 매장 목록 조회
    public List<StoreResponse> getMyStores(
            Long memberId
    ) {

        validateSeller(memberId);

        return storeRepository.findByMember_Id(memberId)
                .stream()
                .map(StoreResponse::from)
                .toList();
    }


    // 4. 매장 정보 수정
    @Transactional
    public StoreResponse updateStore(
            Long memberId,
            Long storeId,
            StoreUpdateRequest request
    ) {

        validateSeller(memberId);

        Store store = findStore(storeId);

        validateOwnership(store, memberId);


        // 매장 활성 상태 확인
        if (!store.isActive()) {

            throw new BusinessException(
                    ErrorCode.STORE_INACTIVE
            );
        }


        // 기존 주소 및 좌표
        String roadAddress = store.getAddress();

        BigDecimal latitude = store.getLatitude();

        BigDecimal longitude = store.getLongitude();


        // 주소 변경 여부 확인
        if (!normalizeAddress(roadAddress).equals(
                normalizeAddress(request.address())
        )) {

            // 변경된 실제 도로명주소 검증
            AddressResponse address =
                    addressService.resolveAddress(
                            request.address()
                    );


            // 변경된 주소의 실제 좌표 조회
            CoordinateResponse coordinate =
                    coordinateService.getCoordinate(address);


            roadAddress = address.roadAddress();

            latitude = coordinate.latitude();

            longitude = coordinate.longitude();
        }


        // 매장 정보 수정
        store.update(
                request.name().trim(),
                trimToNull(request.description()),
                roadAddress,
                trimToNull(request.detailAddress()),
                latitude,
                longitude,
                request.phone().replace("-", "")
        );


        storeRepository.flush();

        return StoreResponse.from(store);
    }


    // 5. 매장 비활성화
    @Transactional
    public void deactivateStore(
            Long memberId,
            Long storeId
    ) {

        validateSeller(memberId);

        Store store = findStore(storeId);

        validateOwnership(store, memberId);


        if (store.isInactive()) {

            throw new BusinessException(
                    ErrorCode.STORE_ALREADY_INACTIVE
            );
        }

        store.deactivate();
    }


    // 6. 매장 존재 여부 확인
    private Store findStore(Long storeId) {

        return storeRepository.findById(storeId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.STORE_NOT_FOUND
                        )
                );
    }


    // 7. 판매자 회원 검증
    private Member validateSeller(Long memberId) {

        Member member =
                memberRepository.findById(memberId)
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.MEMBER_NOT_FOUND
                                )
                        );


        if (member.getStatus() != MemberStatus.ACTIVE) {

            throw new BusinessException(
                    ErrorCode.INACTIVE_MEMBER
            );
        }


        if (member.getRole() != MemberRole.SELLER) {

            throw new BusinessException(
                    ErrorCode.SELLER_REQUIRED
            );
        }

        return member;
    }


    // 8. 매장 소유권 검증
    private void validateOwnership(
            Store store,
            Long memberId
    ) {

        if (!store.isOwnedBy(memberId)) {

            throw new BusinessException(
                    ErrorCode.STORE_ACCESS_DENIED
            );
        }
    }


    // 9. 선택 입력값 정리
    private String trimToNull(String value) {

        if (value == null || value.isBlank()) {

            return null;
        }

        return value.trim();
    }


    // 10. 주소 비교를 위한 공백 정리
    private String normalizeAddress(String address) {

        return address.trim()
                .replaceAll("\\s+", " ");
    }
    // 지도 화면 내 운영 매장 및 실제 판매 가능 재고 조회
    public List<StoreResponse> getMapStores(double minLatitude, double maxLatitude,
                                            double minLongitude, double maxLongitude) {
        if (!Double.isFinite(minLatitude) || !Double.isFinite(maxLatitude)
                || !Double.isFinite(minLongitude) || !Double.isFinite(maxLongitude)
                || minLatitude < -90 || maxLatitude > 90
                || minLongitude < -180 || maxLongitude > 180
                || minLatitude >= maxLatitude || minLongitude >= maxLongitude) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "잘못된 지도 영역입니다.");
        }
        List<Store> stores = storeRepository
                .findByStatusAndLatitudeBetweenAndLongitudeBetweenOrderByIdAsc(
                        StoreStatus.ACTIVE, BigDecimal.valueOf(minLatitude),
                        BigDecimal.valueOf(maxLatitude), BigDecimal.valueOf(minLongitude),
                        BigDecimal.valueOf(maxLongitude), PageRequest.of(0, 501));
        if (stores.size() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "지도를 확대해 주세요.");
        }
        if (stores.isEmpty()) return List.of();
        Map<Long, Object[]> totals = new HashMap<>();
        for (Object[] row : productRepository.summarizeMapStock(
                stores.stream().map(Store::getId).toList(), StoreStatus.ACTIVE,
                ProductStatus.ON_SALE, LocalDateTime.now(ZoneOffset.UTC))) {
            totals.put(((Number) row[0]).longValue(), row);
        }
        return stores.stream().map(store -> {
            Object[] row = totals.get(store.getId());
            return StoreResponse.from(store, row == null ? 0L : ((Number) row[1]).longValue(),
                    row == null ? 0L : ((Number) row[2]).longValue());
        }).toList();
    }

}
