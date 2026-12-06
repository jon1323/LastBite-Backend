package com.lastbite.backend.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.http.HttpStatus;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 비즈니스 로직 예외
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(
            BusinessException e
    ) {

        ErrorCode errorCode = e.getErrorCode();

        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ErrorResponse.of(errorCode));
    }

    // DTO 입력값 검증 실패
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            MethodArgumentNotValidException e
    ) {

        String message = e.getBindingResult()
                .getAllErrors()
                .stream()
                .map(error -> error.getDefaultMessage())
                .filter(value -> value != null)
                .findFirst()
                .orElse("입력값이 올바르지 않습니다.");

        return ResponseEntity
                .badRequest()
                .body(
                        ErrorResponse.of(
                                ErrorCode.INVALID_INPUT,
                                message
                        )
                );
    }

    // 잘못된 JSON 또는 Enum 입력
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleInvalidJson(
            HttpMessageNotReadableException e
    ) {

        return ResponseEntity
                .badRequest()
                .body(
                        ErrorResponse.of(
                                ErrorCode.INVALID_INPUT,
                                "요청 데이터 형식이 올바르지 않습니다."
                        )
                );
    }

    // ==============================
// 이미지 최대 용량 초과
// ==============================

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSizeExceeded(
            MaxUploadSizeExceededException e
    ) {

        ErrorCode errorCode =
                ErrorCode.PRODUCT_IMAGE_SIZE_EXCEEDED;

        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ErrorResponse.of(errorCode));
    }


// ==============================
// 이미지 파일 누락
// ==============================

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handleMissingRequestPart(
            MissingServletRequestPartException e
    ) {

        ErrorCode errorCode =
                ErrorCode.INVALID_INPUT;

        return ResponseEntity
                .status(errorCode.getStatus())
                .body(
                        ErrorResponse.of(
                                errorCode,
                                "필수 요청 항목이 누락되었습니다."
                        )
                );
    }


    // ==============================
    // 지원하지 않는 요청 형식
    // ==============================

        @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
        public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(
                HttpMediaTypeNotSupportedException e
        ) {

            return ResponseEntity
                    .status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                    .body(
                            new ErrorResponse(
                                    415,
                                    "UNSUPPORTED_MEDIA_TYPE",
                                    "지원하지 않는 요청 형식입니다.",
                                    java.time.Instant.now()
                            )
                    );
        }
}