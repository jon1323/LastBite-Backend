package com.lastbite.backend.service;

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

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StoreService {

    private final StoreRepository storeRepository;
    private final MemberRepository memberRepository;


    // 1. 매장 등록
    @Transactional
    public StoreResponse createStore(
            Long memberId,
            StoreCreateRequest request
    ) {

        Member member = validateSeller(memberId);

        Store store = Store.builder()
                .member(member)
                .name(request.name().trim())
                .description(trimToNull(request.description()))
                .address(request.address().trim())
                .detailAddress(trimToNull(request.detailAddress()))
                .latitude(request.latitude())
                .longitude(request.longitude())
                .phone(request.phone().replace("-", ""))
                .status(StoreStatus.ACTIVE)
                .build();

        Store savedStore = storeRepository.saveAndFlush(store);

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
    public List<StoreResponse> getMyStores(Long memberId) {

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

        if (!store.isActive()) {
            throw new BusinessException(
                    ErrorCode.STORE_INACTIVE
            );
        }

        store.update(
                request.name().trim(),
                trimToNull(request.description()),
                request.address().trim(),
                trimToNull(request.detailAddress()),
                request.latitude(),
                request.longitude(),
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
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.STORE_NOT_FOUND
                ));
    }


    // 7. 판매자 회원 검증
    private Member validateSeller(Long memberId) {

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.MEMBER_NOT_FOUND
                ));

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
}