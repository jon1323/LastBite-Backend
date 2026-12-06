package com.lastbite.backend.dto.member;

import com.lastbite.backend.entity.Member;
import com.lastbite.backend.entity.enums.MemberRole;
import com.lastbite.backend.entity.enums.MemberStatus;

import java.time.LocalDateTime;

public record MemberResponse(

        Long memberId,
        String email,
        String name,
        String phone,
        MemberRole role,
        MemberStatus status,
        LocalDateTime createdAt

) {

    public static MemberResponse from(Member member) {

        return new MemberResponse(
                member.getId(),
                member.getEmail(),
                member.getName(),
                member.getPhone(),
                member.getRole(),
                member.getStatus(),
                member.getCreatedAt()
        );
    }
}