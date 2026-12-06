package com.lastbite.backend.dto.auth;

import com.lastbite.backend.entity.Member;
import com.lastbite.backend.entity.enums.MemberRole;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class SignupResponse {

    private Long memberId;
    private String email;
    private String name;
    private MemberRole role;
    private String message;

    public static SignupResponse from(Member member) {

        return SignupResponse.builder()
                .memberId(member.getId())
                .email(member.getEmail())
                .name(member.getName())
                .role(member.getRole())
                .message("회원가입이 완료되었습니다.")
                .build();
    }
}