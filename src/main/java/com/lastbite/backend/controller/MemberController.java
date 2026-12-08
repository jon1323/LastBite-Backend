package com.lastbite.backend.controller;

import com.lastbite.backend.dto.member.MemberResponse;
import com.lastbite.backend.dto.member.MemberUpdateRequest;
import com.lastbite.backend.dto.member.PasswordChangeRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.security.access.prepost.PreAuthorize;
import com.lastbite.backend.security.CustomUserDetails;
import com.lastbite.backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final AuthService authService;

    // 로그인한 회원 정보 조회
    @GetMapping("/me")
    public ResponseEntity<MemberResponse> getMyInfo(
            @AuthenticationPrincipal
            CustomUserDetails userDetails
    ) {

        MemberResponse response =
                authService.getMyInfo(
                        userDetails.getMemberId()
                );

        return ResponseEntity.ok(response);
    }
    @PatchMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MemberResponse> updateMyInfo(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody MemberUpdateRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(authService.updateMyInfo(userDetails.getMemberId(), request));
    }

    @PatchMapping("/me/password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody PasswordChangeRequest request) {
        authService.changePassword(userDetails.getMemberId(), request);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
