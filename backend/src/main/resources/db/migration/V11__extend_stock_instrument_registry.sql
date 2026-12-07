ALTER TABLE stocks
    ADD COLUMN exchange VARCHAR(20),
    ADD COLUMN symbol_token VARCHAR(50),
    ADD COLUMN trading_symbol VARCHAR(100),
    ADD COLUMN instrument_source VARCHAR(20)
        NOT NULL DEFAULT 'INTERNAL',
    ADD COLUMN instrument_synced_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE stocks
    ADD CONSTRAINT chk_stock_instrument_source
    CHECK (
        instrument_source IN ('INTERNAL', 'ANGEL_ONE')
    );

ALTER TABLE stocks
    ADD CONSTRAINT chk_stock_instrument_identity
    CHECK (
        instrument_source = 'INTERNAL'
        OR (
            exchange IS NOT NULL
            AND symbol_token IS NOT NULL
            AND trading_symbol IS NOT NULL
            AND instrument_synced_at IS NOT NULL
        )
    );

CREATE UNIQUE INDEX uk_stocks_exchange_token
    ON stocks(exchange, symbol_token)
    WHERE symbol_token IS NOT NULL;

CREATE INDEX idx_stocks_instrument_source
    ON stocks(instrument_source);