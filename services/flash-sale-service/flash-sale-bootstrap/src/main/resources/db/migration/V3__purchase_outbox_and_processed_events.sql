CREATE TABLE purchase_outbox (
    purchase_id   CHAR(36)     NOT NULL,
    item_id       CHAR(36)     NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    event_type    VARCHAR(50)  NOT NULL,
    payload       JSON         NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    published_at  DATETIME(6)  NULL,
    completed_at  DATETIME(6)  NULL,
    PRIMARY KEY (purchase_id),
    INDEX idx_purchase_outbox_status_created (status, created_at)
);

CREATE TABLE processed_events (
    purchase_id   CHAR(36)     NOT NULL,
    item_id       CHAR(36)     NOT NULL,
    user_id       CHAR(36)     NOT NULL,
    quantity      INT          NOT NULL,
    price_minor   BIGINT       NOT NULL,
    processed_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (purchase_id)
);
