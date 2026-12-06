ALTER TABLE pickup

    MODIFY COLUMN verification_code
        VARCHAR(255) NULL,

    ADD COLUMN qr_issued_at
        DATETIME(6) NULL
        AFTER verification_code,

    ADD COLUMN qr_expires_at
        DATETIME(6) NULL
        AFTER qr_issued_at,

    ADD CONSTRAINT chk_pickup_qr_time
        CHECK (
            (
                qr_issued_at IS NULL
                AND qr_expires_at IS NULL
            )
            OR
            (
                qr_issued_at IS NOT NULL
                AND qr_expires_at IS NOT NULL
                AND qr_expires_at > qr_issued_at
            )
        );