package com.lastbite.backend.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // ==============================
    // 공통 오류
    // ==============================

    INVALID_INPUT(
            HttpStatus.BAD_REQUEST,
            "입력값이 올바르지 않습니다."
    ),

    INTERNAL_SERVER_ERROR(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "서버 내부 오류가 발생했습니다."
    ),

    ACCESS_DENIED(
            HttpStatus.FORBIDDEN,
            "접근 권한이 없습니다."
    ),


    // ==============================
    // 회원 및 인증 관련 오류
    // ==============================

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

    CURRENT_PASSWORD_INCORRECT(
            HttpStatus.BAD_REQUEST,
            "현재 비밀번호가 올바르지 않습니다."
    ),

    PASSWORD_UNCHANGED(
            HttpStatus.BAD_REQUEST,
            "기존 비밀번호와 다른 비밀번호를 입력해주세요."
    ),

    INACTIVE_MEMBER(
            HttpStatus.FORBIDDEN,
            "이용할 수 없는 계정입니다."
    ),


    // ==============================
    // 매장 관련 오류
    // ==============================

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


    // ==============================
    // 주소 검색 및 좌표 관련 오류
    // ==============================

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

    ADDRESS_COORDINATE_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "해당 주소의 좌표 정보를 찾을 수 없습니다."
    ),

    COORDINATE_CONVERSION_ERROR(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "주소 좌표 변환 중 오류가 발생했습니다."
    ),


    // ==============================
    // 카테고리 관련 오류
    // ==============================

    CATEGORY_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "카테고리를 찾을 수 없습니다."
    ),

    CATEGORY_INACTIVE(
            HttpStatus.CONFLICT,
            "비활성화된 카테고리입니다."
    ),


    // ==============================
    // 상품 관련 오류
    // ==============================

    PRODUCT_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "상품 정보를 찾을 수 없습니다."
    ),

    PRODUCT_ACCESS_DENIED(
            HttpStatus.FORBIDDEN,
            "해당 상품에 대한 관리 권한이 없습니다."
    ),

    INVALID_PRODUCT_PRICE(
            HttpStatus.BAD_REQUEST,
            "할인 가격은 정상 가격보다 낮아야 합니다."
    ),

    INVALID_PRODUCT_STOCK(
            HttpStatus.BAD_REQUEST,
            "상품 재고 수량이 올바르지 않습니다."
    ),

    INVALID_PRODUCT_TIME(
            HttpStatus.BAD_REQUEST,
            "예약 마감 및 픽업 시간이 올바르지 않습니다."
    ),

    PRODUCT_SOLD_OUT(
            HttpStatus.CONFLICT,
            "상품이 품절되었습니다."
    ),

    PRODUCT_EXPIRED(
            HttpStatus.CONFLICT,
            "판매가 마감된 상품입니다."
    ),

    PRODUCT_HIDDEN(
            HttpStatus.CONFLICT,
            "판매가 중단된 상품입니다."
    ),

    PRODUCT_HAS_ACTIVE_RESERVATIONS(
            HttpStatus.CONFLICT,
            "진행 중인 예약이 있어 상품 정보를 변경할 수 없습니다."
    ),

    // ==============================
    // 상품 이미지 관련 오류
    // ==============================

    PRODUCT_IMAGE_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "상품 이미지를 찾을 수 없습니다."
    ),

    PRODUCT_IMAGE_LIMIT_EXCEEDED(
            HttpStatus.BAD_REQUEST,
            "상품 이미지는 최대 5장까지 등록할 수 있습니다."
    ),

    PRODUCT_IMAGE_EMPTY(
            HttpStatus.BAD_REQUEST,
            "업로드할 이미지가 없습니다."
    ),

    PRODUCT_IMAGE_INVALID_TYPE(
            HttpStatus.BAD_REQUEST,
            "지원하지 않는 이미지 형식입니다."
    ),

    PRODUCT_IMAGE_SIZE_EXCEEDED(
            HttpStatus.PAYLOAD_TOO_LARGE,
            "이미지 크기는 10MB를 초과할 수 없습니다."
    ),

    PRODUCT_IMAGE_UPLOAD_FAILED(
            HttpStatus.BAD_GATEWAY,
            "상품 이미지 업로드에 실패했습니다."
    ),

    PRODUCT_IMAGE_DELETE_FAILED(
            HttpStatus.BAD_GATEWAY,
            "상품 이미지 삭제에 실패했습니다."
    ),

    PRODUCT_IMAGE_URL_GENERATION_FAILED(
            HttpStatus.BAD_GATEWAY,
            "상품 이미지 조회 URL 생성에 실패했습니다."
    ),

    // ==============================
    // 예약 관련 오류
    // ==============================

    CONSUMER_REQUIRED(
            HttpStatus.FORBIDDEN,
            "소비자 회원만 이용할 수 있습니다."
    ),

    RESERVATION_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "예약 정보를 찾을 수 없습니다."
    ),

    RESERVATION_ACCESS_DENIED(
            HttpStatus.FORBIDDEN,
            "해당 예약에 대한 접근 권한이 없습니다."
    ),

    INVALID_RESERVATION_QUANTITY(
            HttpStatus.BAD_REQUEST,
            "예약 수량이 올바르지 않습니다."
    ),

    INSUFFICIENT_STOCK(
            HttpStatus.CONFLICT,
            "상품의 남은 재고가 부족합니다."
    ),

    INVALID_RESERVATION_AMOUNT(
            HttpStatus.BAD_REQUEST,
            "예약 금액이 올바르지 않습니다."
    ),

    RESERVATION_ALREADY_CANCELLED(
            HttpStatus.CONFLICT,
            "이미 취소된 예약입니다."
    ),

    RESERVATION_ALREADY_COMPLETED(
            HttpStatus.CONFLICT,
            "이미 픽업이 완료된 예약입니다."
    ),

    RESERVATION_CANCEL_DEADLINE_EXCEEDED(
            HttpStatus.CONFLICT,
            "예약 취소 가능 시간이 지났습니다."
    ),

    RESERVATION_INVALID_STATUS(
            HttpStatus.CONFLICT,
            "현재 예약 상태에서는 해당 작업을 수행할 수 없습니다."
    ),

    RESERVATION_NUMBER_GENERATION_FAILED(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "예약 번호를 생성하지 못했습니다."
    ),

    // ==============================
    // 픽업 관련 오류
    // ==============================

    PICKUP_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "픽업 정보를 찾을 수 없습니다."
    ),

    PICKUP_ACCESS_DENIED(
            HttpStatus.FORBIDDEN,
            "해당 픽업에 대한 접근 권한이 없습니다."
    ),

    PICKUP_INVALID_CODE(
            HttpStatus.BAD_REQUEST,
            "픽업 인증 코드가 올바르지 않습니다."
    ),

    PICKUP_ALREADY_COMPLETED(
            HttpStatus.CONFLICT,
            "이미 픽업이 완료되었습니다."
    ),

    PICKUP_NOT_STARTED(
            HttpStatus.CONFLICT,
            "아직 픽업 가능 시간이 아닙니다."
    ),

    PICKUP_EXPIRED(
            HttpStatus.CONFLICT,
            "픽업 가능 시간이 지났습니다."
    ),

    PICKUP_INVALID_STATUS(
            HttpStatus.CONFLICT,
            "현재 픽업 상태에서는 해당 작업을 수행할 수 없습니다."
    ),
    // ==============================
    // QR 픽업 인증 관련 오류
    // ==============================

    QR_TOKEN_NOT_ISSUED(
            HttpStatus.CONFLICT,
            "발급된 QR 코드가 없습니다."
    ),

    QR_TOKEN_INVALID(
            HttpStatus.BAD_REQUEST,
            "유효하지 않은 QR 코드입니다."
    ),

    QR_TOKEN_EXPIRED(
            HttpStatus.CONFLICT,
            "QR 코드의 유효기간이 만료되었습니다."
    ),

    QR_TOKEN_ISSUE_TOO_FREQUENT(
            HttpStatus.TOO_MANY_REQUESTS,
            "잠시 후 QR 코드를 다시 발급해 주세요."
    ),

    QR_TOKEN_GENERATION_FAILED(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "QR 코드 생성에 실패했습니다."
    );


    // ==============================
    // 오류 응답 필드
    // ==============================

    private final HttpStatus status;
    private final String message;
}