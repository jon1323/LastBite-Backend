package com.lastbite.backend.controller;

import com.lastbite.backend.dto.product.ProductCreateRequest;
import com.lastbite.backend.dto.product.ProductUpdateRequest;
import com.lastbite.backend.dto.product.ProductResponse;
import com.lastbite.backend.dto.product.ProductSearchRequest;

import com.lastbite.backend.security.CustomUserDetails;
import com.lastbite.backend.service.ProductService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;


    // ==============================
    // 상품 등록
    // ==============================

    @PostMapping
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ProductResponse> createProduct(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @Valid
            @RequestBody
            ProductCreateRequest request

    ) {

        ProductResponse response =
                productService.createProduct(
                        userDetails.getMemberId(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    // ==============================
    // 소비자 상품 목록 조회 및 검색
    // ==============================

    @GetMapping
    public ResponseEntity<List<ProductResponse>> searchProducts(

            @Valid
            @ModelAttribute
            ProductSearchRequest request

    ) {

        List<ProductResponse> response =
                productService.searchProducts(request);

        return ResponseEntity.ok(response);
    }


    // ==============================
    // 소비자 상품 상세 조회
    // ==============================

    @GetMapping("/{productId}")
    public ResponseEntity<ProductResponse> getProduct(

            @PathVariable("productId")
            Long productId

    ) {

        ProductResponse response =
                productService.getProduct(productId);

        return ResponseEntity.ok(response);
    }


    // ==============================
    // 판매자 전체 상품 조회
    // ==============================

    @GetMapping("/me")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<List<ProductResponse>> getMyProducts(

            @AuthenticationPrincipal
            CustomUserDetails userDetails

    ) {

        List<ProductResponse> response =
                productService.getMyProducts(
                        userDetails.getMemberId()
                );

        return ResponseEntity.ok(response);
    }


    // ==============================
    // 판매자 상품 상세 조회
    // ==============================

    @GetMapping("/me/{productId}")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ProductResponse> getMyProduct(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("productId")
            Long productId

    ) {

        ProductResponse response =
                productService.getMyProduct(
                        userDetails.getMemberId(),
                        productId
                );

        return ResponseEntity.ok(response);
    }


    // ==============================
    // 상품 수정
    // ==============================

    @PutMapping("/{productId}")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ProductResponse> updateProduct(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("productId")
            Long productId,

            @Valid
            @RequestBody
            ProductUpdateRequest request

    ) {

        ProductResponse response =
                productService.updateProduct(
                        userDetails.getMemberId(),
                        productId,
                        request
                );

        return ResponseEntity.ok(response);
    }


    // ==============================
    // 상품 판매 중단
    // ==============================

    @DeleteMapping("/{productId}")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<Void> hideProduct(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("productId")
            Long productId

    ) {

        productService.hideProduct(
                userDetails.getMemberId(),
                productId
        );

        return ResponseEntity.noContent().build();
    }
}