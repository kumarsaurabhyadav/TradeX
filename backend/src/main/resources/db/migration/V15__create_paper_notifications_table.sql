CREATE TABLE paper_notifications (

    event_id VARCHAR(36) PRIMARY KEY,

    user_id BIGINT NOT NULL,

    event_type VARCHAR(30) NOT NULL,

    order_id BIGINT NOT NULL,

    stock_id BIGINT NOT NULL,

    occurred_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_paper_notification_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_paper_notification_type
        CHECK (
            event_type IN (
                'ORDER_PLACED',
                'ORDER_EXECUTED',
                'ORDER_CANCELLED',
                'ORDER_REJECTED'
            )
        ),

    CONSTRAINT chk_paper_notification_order
        CHECK (order_id > 0),

    CONSTRAINT chk_paper_notification_stock
        CHECK (stock_id > 0)

);


CREATE INDEX idx_paper_notifications_user_history

    ON paper_notifications (
        user_id,
        occurred_at DESC,
        event_id DESC
    );