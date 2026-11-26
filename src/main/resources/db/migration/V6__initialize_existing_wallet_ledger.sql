INSERT INTO ledger_transactions (
    id,
    reference_id,
    transaction_type,
    amount
)
SELECT
    gen_random_uuid(),
    'INITIAL_FUNDING:' || id,
    'INITIAL_FUNDING',
    available_balance + locked_balance
FROM wallets
WHERE available_balance + locked_balance > 0
ON CONFLICT (reference_id) DO NOTHING;


INSERT INTO ledger_entries (
    transaction_id,
    wallet_id,
    account_type,
    entry_type,
    amount,
    description
)
SELECT
    t.id,
    NULL,
    'SYSTEM_FUNDING',
    'DEBIT',
    t.amount,
    'Opening virtual balance'
FROM ledger_transactions t
WHERE t.transaction_type = 'INITIAL_FUNDING'
ON CONFLICT (transaction_id, entry_type)
DO NOTHING;


INSERT INTO ledger_entries (
    transaction_id,
    wallet_id,
    account_type,
    entry_type,
    amount,
    description
)
SELECT
    t.id,
    w.id,
    'AVAILABLE_FUNDS',
    'CREDIT',
    t.amount,
    'Opening virtual balance'
FROM ledger_transactions t
JOIN wallets w
    ON t.reference_id = 'INITIAL_FUNDING:' || w.id
WHERE t.transaction_type = 'INITIAL_FUNDING'
ON CONFLICT (transaction_id, entry_type)
DO NOTHING;