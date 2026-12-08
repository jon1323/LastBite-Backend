package com.lastbite.backend.controller;

import com.lastbite.backend.dto.pickup.PickupResponse;
import com.lastbite.backend.dto.pickup.PickupQrResponse;
import com.lastbite.backend.dto.pickup.PickupQrVerifyRequest;
import com.lastbite.backend.dto.pickup.PickupQrVerifyResponse;
import com.lastbite.backend.dto.pickup.PickupCompleteRequest;

import com.lastbite.backend.entity.enums.PickupStatus;
import com.lastbite.backend.security.CustomUserDetails;
import com.lastbite.backend.service.PickupService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pickups")
@RequiredArgsConstructor
public class PickupController {

    private final PickupService pickupService;


    // ==============================
    // 소비자 픽업 정보 조회
    // ==============================

    @GetMapping("/me/{reservationId}")
    @PreAuthorize("hasRole('CONSUMER')")
    public ResponseEntity<PickupResponse> getMyPickup(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("reservationId")
            Long reservationId

    ) {

        PickupResponse response =
                pickupService.getMyPickup(
                        userDetails.getMemberId(),
                        reservationId
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }


    // ==============================
    // 소비자 QR 발급 및 재발급
    // ==============================

    @PostMapping("/{reservationId}/qr")
    @PreAuthorize("hasRole('CONSUMER')")
    public ResponseEntity<PickupQrResponse> issueQrToken(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("reservationId")
            Long reservationId

    ) {

        PickupQrResponse response =
                pickupService.issueQrToken(
                        userDetails.getMemberId(),
                        reservationId
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }


    // ==============================
    // 판매자 픽업 목록 조회
    // ==============================

    @GetMapping("/seller")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<List<PickupResponse>> getSellerPickups(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @RequestParam(
                    name = "status",
                    required = false
            )
            PickupStatus status

    ) {

        List<PickupResponse> response =
                pickupService.getSellerPickups(
                        userDetails.getMemberId(),
                        status
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }


    // ==============================
    // 판매자 픽업 상세 조회
    // ==============================

    @GetMapping("/seller/{reservationId}")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<PickupResponse> getSellerPickup(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("reservationId")
            Long reservationId

    ) {

        PickupResponse response =
                pickupService.getSellerPickup(
                        userDetails.getMemberId(),
                        reservationId
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }


    // ==============================
    // 판매자 QR 인증
    // ==============================

    @PostMapping("/verify")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<PickupQrVerifyResponse> verifyQrToken(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @Valid
            @RequestBody
            PickupQrVerifyRequest request

    ) {

        PickupQrVerifyResponse response =
                pickupService.verifyQrToken(
                        userDetails.getMemberId(),
                        request
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }


    // ==============================
    // 판매자 픽업 완료
    // ==============================

    @PostMapping("/{reservationId}/complete")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<PickupResponse> completePickup(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("reservationId")
            Long reservationId,

            @Valid
            @RequestBody
            PickupCompleteRequest request

    ) {

        PickupResponse response =
                pickupService.completePickup(
                        userDetails.getMemberId(),
                        reservationId,
                        request
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
    // ==============================
    // 판매자 수동 픽업 완료
    // ==============================

    @PostMapping("/{reservationId}/manual-complete")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<PickupResponse> completePickupManually(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable("reservationId") Long reservationId
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(pickupService.completePickupManually(
                        userDetails.getMemberId(), reservationId));
    }
}
