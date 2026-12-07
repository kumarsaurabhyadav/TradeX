ALTER TABLE stocks
    ALTER COLUMN current_price DROP NOT NULL,
    ALTER COLUMN previous_close DROP NOT NULL;

ALTER TABLE stocks
    ADD CONSTRAINT chk_internal_stock_prices
    CHECK (
        instrument_source <> 'INTERNAL'
        OR (
            current_price IS NOT NULL
            AND previous_close IS NOT NULL
        )
    );