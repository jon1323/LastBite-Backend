-- =============================================
-- LastBite Initial Database Schema
-- Version: V1
-- Database: MySQL
-- =============================================


-- 1. 회원
CREATE TABLE member (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    name VARCHAR(50) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT uk_member_email UNIQUE (email),

    CONSTRAINT chk_member_role
        CHECK (role IN ('CONSUMER', 'SELLER')),

    CONSTRAINT chk_member_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED'))
);


-- 2. 매장
CREATE TABLE store (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    address VARCHAR(255) NOT NULL,
    detail_address VARCHAR(100),
    latitude DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_store_member
        FOREIGN KEY (member_id)
        REFERENCES member(id),

    CONSTRAINT chk_store_latitude
        CHECK (latitude BETWEEN -90 AND 90),

    CONSTRAINT chk_store_longitude
        CHECK (longitude BETWEEN -180 AND 180),

    CONSTRAINT chk_store_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'CLOSED')),

    INDEX idx_store_member (member_id),
    INDEX idx_store_location (latitude, longitude)
);


-- 3. 카테고리
CREATE TABLE category (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    CONSTRAINT uk_category_name UNIQUE (name),

    CONSTRAINT chk_category_sort_order
        CHECK (sort_order >= 0)
);


-- 4. 상품
CREATE TABLE product (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    store_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    original_price INT NOT NULL,
    discount_price INT NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    deadline DATETIME(6) NOT NULL,
    pickup_start_at DATETIME(6) NOT NULL,
    pickup_end_at DATETIME(6) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ON_SALE',
    created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_product_store
        FOREIGN KEY (store_id)
        REFERENCES store(id),

    CONSTRAINT fk_product_category
        FOREIGN KEY (category_id)
        REFERENCES category(id),

    CONSTRAINT chk_product_original_price
        CHECK (original_price > 0),

    CONSTRAINT chk_product_discount_price
        CHECK (
            discount_price > 0
            AND discount_price <= original_price
        ),

    CONSTRAINT chk_product_stock
        CHECK (stock >= 0),

    CONSTRAINT chk_product_pickup_time
        CHECK (pickup_start_at < pickup_end_at),

    CONSTRAINT chk_product_deadline
        CHECK (deadline <= pickup_end_at),

    CONSTRAINT chk_product_status
        CHECK (
            status IN (
                'ON_SALE',
                'SOLD_OUT',
                'EXPIRED',
                'HIDDEN'
            )
        ),

    INDEX idx_product_store (store_id),
    INDEX idx_product_category (category_id),
    INDEX idx_product_status_deadline (status, deadline)
);


-- 5. 상품 이미지
CREATE TABLE product_image (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    object_key VARCHAR(512) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_product_image_product
        FOREIGN KEY (product_id)
        REFERENCES product(id),

    CONSTRAINT uk_product_image_object_key
        UNIQUE (object_key),

    CONSTRAINT chk_product_image_sort_order
        CHECK (sort_order >= 0),

    INDEX idx_product_image_product
        (product_id, sort_order)
);


-- 6. 예약
CREATE TABLE reservation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    member_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    reservation_number VARCHAR(50) NOT NULL,
    quantity INT NOT NULL,
    unit_price INT NOT NULL,
    total_price INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED',
    reserved_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),
    cancelled_at DATETIME(6),
    updated_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_reservation_member
        FOREIGN KEY (member_id)
        REFERENCES member(id),

    CONSTRAINT fk_reservation_product
        FOREIGN KEY (product_id)
        REFERENCES product(id),

    CONSTRAINT uk_reservation_number
        UNIQUE (reservation_number),

    CONSTRAINT chk_reservation_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_reservation_unit_price
        CHECK (unit_price > 0),

    CONSTRAINT chk_reservation_total_price
        CHECK (total_price = quantity * unit_price),

    CONSTRAINT chk_reservation_status
        CHECK (
            status IN (
                'CONFIRMED',
                'CANCELLED',
                'COMPLETED',
                'NO_SHOW'
            )
        ),

    INDEX idx_reservation_member
        (member_id, reserved_at),

    INDEX idx_reservation_product
        (product_id, status)
);


-- 7. 픽업
CREATE TABLE pickup (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT NOT NULL,
    verification_code VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    picked_up_at DATETIME(6),
    created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_pickup_reservation
        FOREIGN KEY (reservation_id)
        REFERENCES reservation(id),

    CONSTRAINT uk_pickup_reservation
        UNIQUE (reservation_id),

    CONSTRAINT chk_pickup_status
        CHECK (
            status IN (
                'PENDING',
                'COMPLETED',
                'CANCELLED',
                'EXPIRED'
            )
        )
);