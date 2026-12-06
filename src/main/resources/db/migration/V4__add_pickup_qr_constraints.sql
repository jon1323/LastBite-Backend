-- 기존 숫자 인증 방식의 해시 무효화

UPDATE pickup
SET verification_code = NULL
WHERE verification_code IS NOT NULL
  AND qr_issued_at IS NULL
  AND qr_expires_at IS NULL;


-- QR 토큰 무결성 및 조회 인덱스 추가

ALTER TABLE pickup

    ADD UNIQUE INDEX uk_pickup_verification_code (
        verification_code
    ),

    ADD CONSTRAINT chk_pickup_qr_integrity
        CHECK (
            (
                verification_code IS NULL
                AND qr_issued_at IS NULL
                AND qr_expires_at IS NULL
            )
            OR
            (
                verification_code IS NOT NULL
                AND CHAR_LENGTH(verification_code) = 64
                AND qr_issued_at IS NOT NULL
                AND qr_expires_at IS NOT NULL
                AND qr_expires_at > qr_issued_at
                AND status = 'PENDING'
            )
        );