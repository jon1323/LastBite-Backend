package com.lastbite.backend.controller;

import com.lastbite.backend.dto.member.MemberResponse;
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
}