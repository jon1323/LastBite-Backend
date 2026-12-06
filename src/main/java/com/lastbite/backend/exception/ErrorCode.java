package com.lastbite.backend.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통 오류
    INVALID_INPUT(
            HttpStatus.BAD_REQUEST,
            "입력값이 올바르지 않습니다."
    ),
    INTERNAL_SERVER_ERROR(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "서버 내부 오류가 발생했습니다."
    ),

    // 회원 및 인증 오류
    DUPLICATE_EMAIL(
            HttpStatus.CONFLICT,
            "이미 가입된 이메일입니다."
    ),
    MEMBER_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "회원 정보를 찾을 수 없습니다."
    ),
    INVALID_CREDENTIALS(
            HttpStatus.UNAUTHORIZED,
            "이메일 또는 비밀번호가 올바르지 않습니다."
    ),
    INACTIVE_MEMBER(
            HttpStatus.FORBIDDEN,
            "이용할 수 없는 계정입니다."
    ),
    ACCESS_DENIED(
            HttpStatus.FORBIDDEN,
            "접근 권한이 없습니다."
    ),

    // 매장 오류
    STORE_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "매장 정보를 찾을 수 없습니다."
    ),
    STORE_ACCESS_DENIED(
            HttpStatus.FORBIDDEN,
            "해당 매장에 대한 관리 권한이 없습니다."
    ),
    SELLER_REQUIRED(
            HttpStatus.FORBIDDEN,
            "판매자 회원만 이용할 수 있습니다."
    ),
    STORE_INACTIVE(
            HttpStatus.CONFLICT,
            "비활성화된 매장입니다."
    ),
    STORE_ALREADY_INACTIVE(
            HttpStatus.CONFLICT,
            "이미 비활성화된 매장입니다."
    ),

    // 주소 검색 오류
    ADDRESS_INVALID_KEYWORD(
            HttpStatus.BAD_REQUEST,
            "주소 검색어가 올바르지 않습니다."
    ),
    ADDRESS_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "해당 주소를 찾을 수 없습니다."
    ),
    ADDRESS_API_ERROR(
            HttpStatus.BAD_GATEWAY,
            "주소 검색 API 처리 중 오류가 발생했습니다."
    ),
    ADDRESS_API_UNAVAILABLE(
            HttpStatus.SERVICE_UNAVAILABLE,
            "주소 검색 서비스를 일시적으로 이용할 수 없습니다."
    ),

    // 좌표 조회 및 변환 오류
    ADDRESS_COORDINATE_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "해당 주소의 좌표 정보를 찾을 수 없습니다."
    ),
    COORDINATE_CONVERSION_ERROR(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "주소 좌표 변환 중 오류가 발생했습니다."
    );

    private final HttpStatus status;
    private final String message;
}