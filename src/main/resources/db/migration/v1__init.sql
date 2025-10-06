-- Tenants
CREATE TABLE tenant (
    id CHAR(36) PRIMARY KEY,
    name VARCHAR(128) NOT NULL UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    );

-- Users
CREATE TABLE app_user (
    id CHAR(36) PRIMARY KEY,
    tenant_id CHAR(36) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_tenant (tenant_id),
    CONSTRAINT fk_user_tenant FOREIGN KEY (tenant_id) REFERENCES tenant(id)
    ON DELETE CASCADE ON UPDATE RESTRICT
    );

-- Notifications
CREATE TABLE IF NOT EXISTS notification (
    id CHAR(36) PRIMARY KEY,
    tenant_id CHAR(36) NOT NULL,
    type VARCHAR(16) NOT NULL,      -- EMAIL | SMS | PUSH | IN_APP
    recipient VARCHAR(320) NOT NULL,
    subject VARCHAR(200) NULL,
    body TEXT NULL,
    status VARCHAR(16) NOT NULL,    -- NEW | QUEUED | SENT | FAILED
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_notif_tenant_status_created (tenant_id, status, created_at),
    CONSTRAINT fk_notif_tenant FOREIGN KEY (tenant_id) REFERENCES tenant(id)
    ON DELETE CASCADE ON UPDATE RESTRICT
    );

-- Idempotency cache
-- avoid repetition
CREATE TABLE IF NOT EXISTS idempotency_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id CHAR(36) NOT NULL,
    idempotency_key VARCHAR(80) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    response_status INT NOT NULL,
    response_body TEXT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NULL,
    CONSTRAINT uk_idemp_tenant_key UNIQUE (tenant_id, idempotency_key),
    INDEX idx_idemp_expires (expires_at)
    );

-- Transactional outbox
CREATE TABLE IF NOT EXISTS outbox_event (
    id CHAR(36) PRIMARY KEY,
    tenant_id CHAR(36) NOT NULL,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id CHAR(36) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload LONGTEXT NOT NULL,
    status VARCHAR(16) NOT NULL,        -- PENDING | SENT | FAILED
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_attempt_at TIMESTAMP NULL,
    INDEX idx_outbox_status_nextattempt (status, next_attempt_at),
    CONSTRAINT fk_outbox_tenant FOREIGN KEY (tenant_id) REFERENCES tenant(id)
    ON DELETE CASCADE ON UPDATE RESTRICT
    );

-- Delivery attempts
-- performance log
CREATE TABLE IF NOT EXISTS delivery_attempt (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    notification_id CHAR(36) NOT NULL,
    channel VARCHAR(16) NOT NULL,       -- EMAIL | SMS | ...
    outcome VARCHAR(16) NOT NULL,       -- SUCCESS | FAILURE
    detail TEXT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_attempt_notification (notification_id),
    CONSTRAINT fk_attempt_notification FOREIGN KEY (notification_id) REFERENCES notification(id)
    ON DELETE CASCADE ON UPDATE RESTRICT
    );
