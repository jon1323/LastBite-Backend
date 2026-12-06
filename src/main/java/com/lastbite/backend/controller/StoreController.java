package com.lastbite.backend.controller;

import com.lastbite.backend.dto.store.StoreCreateRequest;
import com.lastbite.backend.dto.store.StoreUpdateRequest;
import com.lastbite.backend.dto.store.StoreResponse;
import com.lastbite.backend.security.CustomUserDetails;
import com.lastbite.backend.service.StoreService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.lastbite.backend.dto.product.ProductResponse;
import com.lastbite.backend.service.ProductService;
import java.util.List;

import java.util.List;

@RestController
@RequestMapping("/api/stores")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;
    private final ProductService productService;


    // 1. 매장 등록
    @PostMapping
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<StoreResponse> createStore(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody StoreCreateRequest request
    ) {

        StoreResponse response = storeService.createStore(
                userDetails.getMemberId(),
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    // 2. 매장 상세 조회
    @GetMapping("/{storeId}")
    public ResponseEntity<StoreResponse> getStore(
            @PathVariable("storeId") Long storeId
    ) {

        StoreResponse response = storeService.getStore(storeId);

        return ResponseEntity.ok(response);
    }


    // 3. 내 매장 목록 조회
    @GetMapping("/me")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<List<StoreResponse>> getMyStores(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {

        List<StoreResponse> response = storeService.getMyStores(
                userDetails.getMemberId()
        );

        return ResponseEntity.ok(response);
    }


    // 4. 매장 정보 수정
    @PutMapping("/{storeId}")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<StoreResponse> updateStore(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("storeId") Long storeId,
            @Valid @RequestBody StoreUpdateRequest request
    ) {

        StoreResponse response = storeService.updateStore(
                userDetails.getMemberId(),
                storeId,
                request
        );

        return ResponseEntity.ok(response);
    }


    // 5. 매장 비활성화
    @DeleteMapping("/{storeId}")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<Void> deactivateStore(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("storeId") Long storeId
    ) {

        storeService.deactivateStore(
                userDetails.getMemberId(),
                storeId
        );

        return ResponseEntity.noContent().build();
    }

    // ==============================
    // 매장별 판매 가능 상품 조회
    // ==============================

    @GetMapping("/{storeId}/products")
    public ResponseEntity<List<ProductResponse>> getStoreProducts(

            @PathVariable("storeId")
            Long storeId

    ) {

        return ResponseEntity.ok(
                productService.getStoreProducts(storeId)
        );
    }
}