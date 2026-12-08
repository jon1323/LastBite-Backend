package com.lastbite.backend.service;

import com.lastbite.backend.dto.auth.LoginRequest;
import com.lastbite.backend.dto.auth.LoginResponse;
import com.lastbite.backend.dto.auth.SignupRequest;
import com.lastbite.backend.dto.auth.SignupResponse;
import com.lastbite.backend.dto.member.MemberResponse;
import com.lastbite.backend.dto.member.MemberUpdateRequest;
import com.lastbite.backend.dto.member.PasswordChangeRequest;
import com.lastbite.backend.entity.Member;
import com.lastbite.backend.entity.enums.MemberStatus;
import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;
import com.lastbite.backend.repository.MemberRepository;
import com.lastbite.backend.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    // 회원가입
    @Transactional
    public SignupResponse signup(SignupRequest request) {

        String email = normalizeEmail(request.email());

        // 이메일 중복 확인
        if (memberRepository.existsByEmail(email)) {

            throw new BusinessException(
                    ErrorCode.DUPLICATE_EMAIL
            );
        }

        // BCrypt 비밀번호 해시
        String encodedPassword =
                passwordEncoder.encode(request.password());

        // 회원 Entity 생성
        Member member = Member.builder()
                .email(email)
                .password(encodedPassword)
                .name(request.name().trim())
                .phone(request.phone().replace("-", ""))
                .role(request.role())
                .status(MemberStatus.ACTIVE)
                .build();

        // AWS RDS에 회원 정보 저장
        try {

            Member savedMember =
                    memberRepository.saveAndFlush(member);

            return SignupResponse.from(savedMember);

        } catch (DataIntegrityViolationException e) {

            // 동시 회원가입 시 이메일 중복 방지
            if (isDuplicateEmail(e)) {

                throw new BusinessException(
                        ErrorCode.DUPLICATE_EMAIL
                );
            }

            throw e;
        }
    }

    // 로그인
    public LoginResponse login(LoginRequest request) {

        String email = normalizeEmail(request.email());

        // BCrypt 비밀번호 길이 제한 확인
        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new BusinessException(
                    ErrorCode.INVALID_CREDENTIALS
            );
        }

        // 실제 회원 조회
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.INVALID_CREDENTIALS
                        )
                );

        // 비밀번호 검증
        if (!passwordEncoder.matches(
                request.password(),
                member.getPassword()
        )) {

            throw new BusinessException(
                    ErrorCode.INVALID_CREDENTIALS
            );
        }

        // 회원 상태 검증
        if (member.getStatus() != MemberStatus.ACTIVE) {

            throw new BusinessException(
                    ErrorCode.INACTIVE_MEMBER
            );
        }

        // JWT Access Token 발급
        String accessToken =
                jwtTokenProvider.generateAccessToken(member);

        // 밀리초를 초 단위로 변환
        long expiresIn =
                jwtTokenProvider.getAccessTokenExpiration()
                        / 1000;

        return new LoginResponse(
                accessToken,
                "Bearer",
                expiresIn,
                MemberResponse.from(member)
        );
    }

    // 로그인한 회원 정보 조회
    public MemberResponse getMyInfo(Long memberId) {

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.MEMBER_NOT_FOUND
                        )
                );

        if (member.getStatus() != MemberStatus.ACTIVE) {

            throw new BusinessException(
                    ErrorCode.INACTIVE_MEMBER
            );
        }

        return MemberResponse.from(member);
    }

    @Transactional
    public MemberResponse updateMyInfo(Long memberId, MemberUpdateRequest request) {
        Member member = findActiveMemberForUpdate(memberId);
        member.updateProfile(request.name().strip(), request.phone().replace("-", ""));
        memberRepository.flush();
        return MemberResponse.from(member);
    }

    @Transactional
    public void changePassword(Long memberId, PasswordChangeRequest request) {
        if (!request.isPasswordByteLengthValid()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        Member member = findActiveMemberForUpdate(memberId);
        if (!passwordEncoder.matches(request.currentPassword(), member.getPassword())) {
            throw new BusinessException(ErrorCode.CURRENT_PASSWORD_INCORRECT);
        }
        if (passwordEncoder.matches(request.newPassword(), member.getPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_UNCHANGED);
        }
        member.changePassword(passwordEncoder.encode(request.newPassword()));
        memberRepository.flush();
    }

    private Member findActiveMemberForUpdate(Long memberId) {
        Member member = memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        if (member.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INACTIVE_MEMBER);
        }
        return member;
    }

    // 이메일 형식 통일
    private String normalizeEmail(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }

    // MySQL 중복 키 오류 확인
    private boolean isDuplicateEmail(Throwable throwable) {

        Throwable cause = throwable;

        while (cause != null) {

            if (cause instanceof java.sql.SQLException sqlException
                    && sqlException.getErrorCode() == 1062) {

                return true;
            }

            cause = cause.getCause();
        }

        return false;
    }
}