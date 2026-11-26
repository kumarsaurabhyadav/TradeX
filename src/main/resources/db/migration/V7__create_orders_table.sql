CREATE TABLE orders (
    id BIGSERIAL PRIMARY KEY,

    user_id BIGINT NOT NULL,
    stock_id BIGINT NOT NULL,

    client_order_id VARCHAR(100) NOT NULL,

    side VARCHAR(10) NOT NULL,
    order_type VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,

    price NUMERIC(19, 4) NOT NULL,
    quantity BIGINT NOT NULL,
    filled_quantity BIGINT NOT NULL DEFAULT 0,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_order_user
        FOREIGN KEY (user_id) REFERENCES users(id),

    CONSTRAINT fk_order_stock
        FOREIGN KEY (stock_id) REFERENCES stocks(id),

    CONSTRAINT uk_user_client_order
        UNIQUE (user_id, client_order_id),

    CONSTRAINT chk_order_price CHECK (price > 0),
    CONSTRAINT chk_order_quantity CHECK (quantity > 0),
    CONSTRAINT chk_filled_quantity
        CHECK (filled_quantity >= 0 AND filled_quantity <= quantity)
);

CREATE INDEX idx_orders_user_id ON orders(user_id);
CREATE INDEX idx_orders_stock_id ON orders(stock_id);
CREATE INDEX idx_orders_status ON orders(status);