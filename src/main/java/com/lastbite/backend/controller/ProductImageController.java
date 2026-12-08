package com.lastbite.backend.controller;

import com.lastbite.backend.dto.product.ProductImageResponse;
import com.lastbite.backend.security.CustomUserDetails;
import com.lastbite.backend.service.ProductImageService;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/products/{productId}/images")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SELLER')")
public class ProductImageController {

    private final ProductImageService productImageService;


    @GetMapping
    public ResponseEntity<List<ProductImageResponse>> getImages(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("productId") Long productId) {
        return ResponseEntity.ok(productImageService.getImages(
                userDetails.getMemberId(), productId));
    }

    // ==============================
    // 상품 이미지 등록
    // ==============================

    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ProductImageResponse> uploadImage(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("productId")
            Long productId,

            @RequestPart("file")
            MultipartFile file

    ) {

        ProductImageResponse response =
                productImageService.uploadImage(
                        userDetails.getMemberId(),
                        productId,
                        file
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    // ==============================
    // 상품 이미지 삭제
    // ==============================

    @DeleteMapping("/{imageId}")
    public ResponseEntity<Void> deleteImage(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("productId")
            Long productId,

            @PathVariable("imageId")
            Long imageId

    ) {

        productImageService.deleteImage(
                userDetails.getMemberId(),
                productId,
                imageId
        );

        return ResponseEntity.noContent().build();
    }
}