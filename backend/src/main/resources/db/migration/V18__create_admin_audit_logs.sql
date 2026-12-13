CREATE TABLE admin_audit_logs (

    id BIGSERIAL PRIMARY KEY,

    admin_user_id BIGINT NOT NULL,

    action VARCHAR(50) NOT NULL,

    target_type VARCHAR(30) NOT NULL,

    target_id BIGINT NOT NULL,

    previous_value VARCHAR(255),

    new_value VARCHAR(255),

    reason VARCHAR(500) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_admin_audit_user
        FOREIGN KEY (admin_user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT

);

CREATE INDEX idx_admin_audit_created_at
    ON admin_audit_logs (created_at DESC, id DESC);

CREATE INDEX idx_admin_audit_admin
    ON admin_audit_logs (admin_user_id, created_at DESC);

CREATE INDEX idx_admin_audit_target
    ON admin_audit_logs (target_type, target_id);