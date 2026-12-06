package com.lastbite.backend.controller;

import com.lastbite.backend.dto.reservation.ReservationCreateRequest;
import com.lastbite.backend.dto.reservation.ReservationResponse;

import com.lastbite.backend.entity.enums.ReservationStatus;
import com.lastbite.backend.security.CustomUserDetails;
import com.lastbite.backend.service.ReservationService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;


    // ==============================
    // 소비자 상품 예약
    // ==============================

    @PostMapping
    @PreAuthorize("hasRole('CONSUMER')")
    public ResponseEntity<ReservationResponse> createReservation(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @Valid
            @RequestBody
            ReservationCreateRequest request

    ) {

        ReservationResponse response =
                reservationService.createReservation(
                        userDetails.getMemberId(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    // ==============================
    // 소비자 예약 목록 조회
    // ==============================

    @GetMapping("/me")
    @PreAuthorize("hasRole('CONSUMER')")
    public ResponseEntity<List<ReservationResponse>> getMyReservations(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @RequestParam(
                    name = "status",
                    required = false
            )
            ReservationStatus status

    ) {

        List<ReservationResponse> response =
                reservationService.getMyReservations(
                        userDetails.getMemberId(),
                        status
                );

        return ResponseEntity.ok(response);
    }


    // ==============================
    // 소비자 예약 상세 조회
    // ==============================

    @GetMapping("/me/{reservationId}")
    @PreAuthorize("hasRole('CONSUMER')")
    public ResponseEntity<ReservationResponse> getMyReservation(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("reservationId")
            Long reservationId

    ) {

        ReservationResponse response =
                reservationService.getMyReservation(
                        userDetails.getMemberId(),
                        reservationId
                );

        return ResponseEntity.ok(response);
    }


    // ==============================
    // 소비자 예약 취소
    // ==============================

    @PatchMapping("/{reservationId}/cancel")
    @PreAuthorize("hasRole('CONSUMER')")
    public ResponseEntity<ReservationResponse> cancelReservation(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("reservationId")
            Long reservationId

    ) {

        ReservationResponse response =
                reservationService.cancelReservation(
                        userDetails.getMemberId(),
                        reservationId
                );

        return ResponseEntity.ok(response);
    }


    // ==============================
    // 판매자 예약 목록 조회
    // ==============================

    @GetMapping("/seller")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<List<ReservationResponse>> getSellerReservations(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @RequestParam(
                    name = "status",
                    required = false
            )
            ReservationStatus status

    ) {

        List<ReservationResponse> response =
                reservationService.getSellerReservations(
                        userDetails.getMemberId(),
                        status
                );

        return ResponseEntity.ok(response);
    }


    // ==============================
    // 판매자 예약 상세 조회
    // ==============================

    @GetMapping("/seller/{reservationId}")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ReservationResponse> getSellerReservation(

            @AuthenticationPrincipal
            CustomUserDetails userDetails,

            @PathVariable("reservationId")
            Long reservationId

    ) {

        ReservationResponse response =
                reservationService.getSellerReservation(
                        userDetails.getMemberId(),
                        reservationId
                );

        return ResponseEntity.ok(response);
    }
}