package com.lastbite.backend.service;

import com.lastbite.backend.exception.BusinessException;
import com.lastbite.backend.exception.ErrorCode;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class S3Service {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${aws.s3.bucket}")
    private String bucket;

    @Value("${aws.s3.presigned-url-expiration}")
    private long presignedUrlExpiration;

    private static final long MAX_FILE_SIZE =
            10L * 1024 * 1024;

    private static final String PRODUCT_PREFIX =
            "products/";


    // ==============================
    // 이미지 업로드
    // ==============================

    public String uploadImage(MultipartFile file) {

        ImageType imageType = validateImage(file);

        String objectKey = PRODUCT_PREFIX
                + UUID.randomUUID()
                + "."
                + imageType.extension;

        PutObjectRequest request =
                PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(objectKey)
                        .contentType(imageType.contentType)
                        .contentLength(file.getSize())
                        .build();

        try (InputStream inputStream =
                     file.getInputStream()) {

            s3Client.putObject(
                    request,
                    RequestBody.fromInputStream(
                            inputStream,
                            file.getSize()
                    )
            );

            return objectKey;

        } catch (IOException | RuntimeException e) {

            log.error(
                    "S3 이미지 업로드 실패: {}",
                    objectKey,
                    e
            );

            throw new BusinessException(
                    ErrorCode.PRODUCT_IMAGE_UPLOAD_FAILED
            );
        }
    }


    // ==============================
    // Presigned URL 생성
    // ==============================

    public String generatePresignedUrl(
            String objectKey
    ) {

        validateObjectKey(objectKey);

        try {

            GetObjectRequest getObjectRequest =
                    GetObjectRequest.builder()
                            .bucket(bucket)
                            .key(objectKey)
                            .build();

            GetObjectPresignRequest presignRequest =
                    GetObjectPresignRequest.builder()
                            .signatureDuration(
                                    Duration.ofMinutes(
                                            presignedUrlExpiration
                                    )
                            )
                            .getObjectRequest(
                                    getObjectRequest
                            )
                            .build();

            return s3Presigner
                    .presignGetObject(presignRequest)
                    .url()
                    .toString();

        } catch (RuntimeException e) {

            log.error(
                    "S3 이미지 URL 생성 실패: {}",
                    objectKey,
                    e
            );

            throw new BusinessException(
                    ErrorCode.PRODUCT_IMAGE_URL_GENERATION_FAILED
            );
        }
    }


    // ==============================
    // 이미지 삭제
    // ==============================

    public void deleteImage(String objectKey) {

        validateObjectKey(objectKey);

        try {

            DeleteObjectRequest request =
                    DeleteObjectRequest.builder()
                            .bucket(bucket)
                            .key(objectKey)
                            .build();

            s3Client.deleteObject(request);

        } catch (RuntimeException e) {

            log.error(
                    "S3 이미지 삭제 실패: {}",
                    objectKey,
                    e
            );

            throw new BusinessException(
                    ErrorCode.PRODUCT_IMAGE_DELETE_FAILED
            );
        }
    }


    // ==============================
    // 이미지 유효성 검증
    // ==============================

    private ImageType validateImage(
            MultipartFile file
    ) {

        if (file == null || file.isEmpty()) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_IMAGE_EMPTY
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_IMAGE_SIZE_EXCEEDED
            );
        }

        String contentType = file.getContentType();

        if (contentType == null) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_IMAGE_INVALID_TYPE
            );
        }

        contentType = contentType
                .trim()
                .toLowerCase(Locale.ROOT);

        ImageType detectedType;

        try (InputStream inputStream =
                     file.getInputStream()) {

            byte[] header =
                    inputStream.readNBytes(12);

            detectedType = detectImageType(header);

        } catch (IOException e) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_IMAGE_UPLOAD_FAILED
            );
        }

        if (detectedType == null
                || !detectedType.contentType
                .equals(contentType)) {

            throw new BusinessException(
                    ErrorCode.PRODUCT_IMAGE_INVALID_TYPE
            );
        }

        return detectedType;
    }


    // ==============================
    // 실제 이미지 형식 판별
    // ==============================

    private ImageType detectImageType(
            byte[] header
    ) {

        // JPEG
        if (startsWith(
                header,
                0xFF, 0xD8, 0xFF
        )) {

            return ImageType.JPEG;
        }

        // PNG
        if (startsWith(
                header,
                0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A
        )) {

            return ImageType.PNG;
        }

        // WEBP
        if (header.length >= 12
                && startsWith(
                header,
                0x52, 0x49, 0x46, 0x46
        )
                && header[8] == 'W'
                && header[9] == 'E'
                && header[10] == 'B'
                && header[11] == 'P') {

            return ImageType.WEBP;
        }

        return null;
    }


    // ==============================
    // 파일 시그니처 비교
    // ==============================

    private boolean startsWith(
            byte[] data,
            int... signature
    ) {

        if (data.length < signature.length) {
            return false;
        }

        for (int i = 0; i < signature.length; i++) {

            if ((data[i] & 0xFF) != signature[i]) {
                return false;
            }
        }

        return true;
    }


    // ==============================
    // S3 Object Key 검증
    // ==============================

    private void validateObjectKey(
            String objectKey
    ) {

        if (objectKey == null
                || !objectKey.matches(
                "^products/"
                        + "[0-9a-f]{8}-"
                        + "[0-9a-f]{4}-"
                        + "[0-9a-f]{4}-"
                        + "[0-9a-f]{4}-"
                        + "[0-9a-f]{12}"
                        + "\\.(jpg|png|webp)$"
        )) {

            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }
    }


    // ==============================
    // 지원 이미지 형식
    // ==============================

    private enum ImageType {

        JPEG("image/jpeg", "jpg"),
        PNG("image/png", "png"),
        WEBP("image/webp", "webp");

        private final String contentType;
        private final String extension;

        ImageType(
                String contentType,
                String extension
        ) {

            this.contentType = contentType;
            this.extension = extension;
        }
    }
}