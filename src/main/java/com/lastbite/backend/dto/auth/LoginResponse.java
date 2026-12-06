package com.lastbite.backend.dto.auth;

import com.lastbite.backend.dto.member.MemberResponse;

public record LoginResponse(

        String accessToken,
        String tokenType,
        long expiresIn,
        MemberResponse member

) {
}