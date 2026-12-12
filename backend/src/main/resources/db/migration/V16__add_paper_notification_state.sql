ALTER TABLE paper_notifications

    ADD COLUMN read_at TIMESTAMPTZ,

    ADD COLUMN dismissed_at TIMESTAMPTZ;


CREATE INDEX idx_paper_notifications_visible_history

    ON paper_notifications (
        user_id,
        occurred_at DESC,
        event_id DESC
    )

    WHERE dismissed_at IS NULL;


CREATE INDEX idx_paper_notifications_unread

    ON paper_notifications (user_id)

    WHERE read_at IS NULL
      AND dismissed_at IS NULL;