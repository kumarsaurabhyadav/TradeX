-- =====================================================
-- V14: Extend ledger for paper trading
-- =====================================================

-- Extend supported transaction types

ALTER TABLE ledger_transactions
DROP CONSTRAINT chk_transaction_type;

ALTER TABLE ledger_transactions
ADD CONSTRAINT chk_transaction_type
CHECK (
    transaction_type IN (
        'INITIAL_FUNDING',
        'FUND_RESERVATION',
        'FUND_RELEASE',
        'TRADE_SETTLEMENT',
        'PAPER_BUY_SETTLEMENT',
        'PAPER_SELL_SETTLEMENT'
    )
);


-- Extend supported account types

ALTER TABLE ledger_entries
DROP CONSTRAINT chk_account_type;

ALTER TABLE ledger_entries
ADD CONSTRAINT chk_account_type
CHECK (
    account_type IN (
        'SYSTEM_FUNDING',
        'AVAILABLE_FUNDS',
        'LOCKED_FUNDS',
        'PAPER_MARKET_CLEARING'
    )
);


-- System accounts do not belong to user wallets

ALTER TABLE ledger_entries
DROP CONSTRAINT chk_account_wallet;

ALTER TABLE ledger_entries
ADD CONSTRAINT chk_account_wallet
CHECK (
    (
        account_type IN (
            'SYSTEM_FUNDING',
            'PAPER_MARKET_CLEARING'
        )
        AND wallet_id IS NULL
    )
    OR
    (
        account_type IN (
            'AVAILABLE_FUNDS',
            'LOCKED_FUNDS'
        )
        AND wallet_id IS NOT NULL
    )
);


-- Index for clearing account reconciliation

CREATE INDEX idx_ledger_paper_market_clearing
ON ledger_entries (
    created_at DESC,
    id DESC
)
WHERE account_type = 'PAPER_MARKET_CLEARING';