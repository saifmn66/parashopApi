-- Extend existing notifications table for idempotency, audience targeting (USER/ADMIN),
-- order metadata, and email delivery tracking.
ALTER TABLE notifications
    ADD COLUMN IF NOT EXISTS event_id VARCHAR(100) NULL AFTER id,
    ADD COLUMN IF NOT EXISTS audience VARCHAR(20) NOT NULL DEFAULT 'ADMIN' AFTER type,
    ADD COLUMN IF NOT EXISTS user_id BIGINT NULL AFTER recipient,
    ADD COLUMN IF NOT EXISTS order_id BIGINT NULL AFTER sku,
    ADD COLUMN IF NOT EXISTS order_number VARCHAR(40) NULL AFTER order_id,
    ADD COLUMN IF NOT EXISTS channel VARCHAR(20) NOT NULL DEFAULT 'IN_APP' AFTER order_number,
    ADD COLUMN IF NOT EXISTS email_sent BIT(1) NOT NULL DEFAULT b'0' AFTER channel;

-- Idempotency: prevent duplicate notification creation per (event_id, audience)
CREATE UNIQUE INDEX uk_notifications_event_audience ON notifications (event_id, audience);
CREATE INDEX idx_notifications_audience ON notifications (audience);
CREATE INDEX idx_notifications_user_id ON notifications (user_id);
CREATE INDEX idx_notifications_order_id ON notifications (order_id);
CREATE INDEX idx_notifications_recipient ON notifications (recipient);

-- Transactional Outbox table for reliable asynchronous event publishing
CREATE TABLE IF NOT EXISTS outbox_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_id VARCHAR(100) NOT NULL,
    aggregate_type VARCHAR(50) NOT NULL,
    aggregate_id VARCHAR(100) NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    exchange_name VARCHAR(120) NOT NULL,
    routing_key VARCHAR(120) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    last_error VARCHAR(1000) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    published_at DATETIME(6) NULL,
    CONSTRAINT pk_outbox_events PRIMARY KEY (id),
    CONSTRAINT uk_outbox_events_event_id UNIQUE (event_id),
    INDEX idx_outbox_status_created (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
